// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 BD Studios Blitar

//! Smooth: the span a clip covers of a video file, written again with
//! `factor` times as many frames a second, the new ones blended between
//! the two frames either side of them.
//!
//! Slow motion plays each frame of a file more than once - at half speed
//! twice - and the eye reads that as stutter. This writes the span with
//! in-between frames (a plain linear blend, no model needed), so the
//! engine has a different frame for every instant of a slowed clip and
//! the motion runs through. The sound of the span is kept as it is, so a
//! clip still lasts as long as it did; only its picture gains frames.
//! The import is never touched; the copy goes in the project's cache.

use std::hash::{Hash, Hasher};
use std::path::{Path, PathBuf};
use std::sync::Arc;

use concat_core::{Frame, FrameRate, Halt, Rational};
use concat_media::audio::{AudioClip, mix_to_file, mux};
use concat_media::{
    DecodeOptions, Decoder, EncodeOptions, Encoder, FrameSink, FrameSource, RateMode, VideoCodec,
};

use crate::jobs::SingleFlight;

/// What one smoothing run covers.
#[derive(Clone, Debug)]
pub struct SmoothRequest {
    /// The media file to read.
    pub media_path: String,
    /// Seconds into the file where the span begins.
    pub start: f64,
    /// Seconds of the file the span covers.
    pub duration: f64,
    /// How many output frames per source frame: 2, 3 or 4.
    pub factor: u32,
    /// Where the copy goes; see [`target_for`].
    pub target: PathBuf,
}

/// The smoothing service: the one-job slot.
pub struct Smoothers {
    gate: Arc<SingleFlight>,
}

/// Where the smoothed copy of `media`'s span lives under `project`.
pub fn target_for(project: &Path, media: &str, start: f64, duration: f64, factor: u32) -> Option<PathBuf> {
    let meta = std::fs::metadata(media).ok()?;
    let mut hasher = std::collections::hash_map::DefaultHasher::new();
    media.hash(&mut hasher);
    meta.len().hash(&mut hasher);
    if let Ok(modified) = meta.modified()
        && let Ok(since) = modified.duration_since(std::time::UNIX_EPOCH)
    {
        since.as_secs().hash(&mut hasher);
    }
    Some(project.join("cache").join(format!(
        "smooth-{:016x}-{}-{}-x{}.mp4",
        hasher.finish(),
        (start * 1000.0).round() as u64,
        (duration * 1000.0).round() as u64,
        factor.clamp(2, 4),
    )))
}

impl Default for Smoothers {
    fn default() -> Self {
        Self::new()
    }
}

impl Smoothers {
    /// A service with its slot free.
    pub fn new() -> Smoothers {
        Smoothers {
            gate: Arc::new(SingleFlight::new()),
        }
    }

    /// Whether a run is going.
    pub fn is_busy(&self) -> bool {
        self.gate.is_busy()
    }

    /// Asks the running job to stop after the frame in hand.
    pub fn cancel(&self) {
        self.gate.cancel();
    }

    /// Writes the copy `request` asks for, or finds it already written.
    pub fn smooth(&self, request: &SmoothRequest, progress: &mut dyn FnMut(f32)) -> Result<PathBuf, Halt> {
        if request.target.is_file() {
            return Ok(request.target.clone());
        }
        if !request.start.is_finite() || !request.duration.is_finite() || request.duration <= 0.0 {
            return Err("nothing to smooth".into());
        }
        let job = self.gate.begin("smooth")?;
        if let Some(folder) = request.target.parent() {
            std::fs::create_dir_all(folder).map_err(|error| format!("{}: {error}", folder.display()))?;
        }
        progress(0.0);
        footage(request, &job, progress)?;
        Ok(request.target.clone())
    }
}

/// The span as the mixer sees it, unchanged: the copy keeps the same
/// length and the same sound as the original span.
fn span_clip(request: &SmoothRequest) -> AudioClip {
    AudioClip {
        path: PathBuf::from(&request.media_path),
        stream: None,
        start: 0.0,
        duration: request.duration,
        source_start: request.start,
        speed: 1.0,
        tempo: Vec::new(),
        preserve_pitch: true,
        volume: 1.0,
        volume_curve: concat_core::animate::Track::new(Vec::new()),
        fade_in: 0.0,
        fade_out: 0.0,
        filter_chain: String::new(),
    }
}

/// `a` blended towards `b` by `t` (0..=1), eight-bit channels.
fn blend(a: &Frame, b: &Frame, t: f32) -> Frame {
    let (pa, pb) = (a.pixels(), b.pixels());
    let mut out = Vec::with_capacity(pa.len());
    let w = (t.clamp(0.0, 1.0) * 256.0) as u32;
    let back = 256 - w;
    for (x, y) in pa.iter().zip(pb.iter()) {
        out.push((((*x as u32 * back) + (*y as u32 * w)) >> 8) as u8);
    }
    Frame::from_rgba(a.width(), a.height(), out).unwrap_or_else(|| a.clone())
}

fn land(partial: &Path, target: &Path, written: Result<(), String>) -> Result<(), String> {
    match written {
        Ok(()) => std::fs::rename(partial, target).map_err(|error| format!("{}: {error}", target.display())),
        Err(error) => {
            let _ = std::fs::remove_file(partial);
            Err(error)
        }
    }
}

/// The span with `factor` times the frames, its sound beside it.
fn footage(request: &SmoothRequest, job: &crate::jobs::Job, progress: &mut dyn FnMut(f32)) -> Result<(), Halt> {
    let info = concat_media::probe(&request.media_path).map_err(|error| error.to_string())?;
    let video = info.video.as_ref().ok_or_else(|| "no video stream".to_owned())?;
    let rate = video.frame_rate;
    let factor = request.factor.clamp(2, 4);
    let width = video.width & !1;
    let height = video.height & !1;
    if width == 0 || height == 0 {
        return Err("the picture is too small to smooth".into());
    }
    let out_rate = FrameRate::approximated(rate.fps().as_f64() * f64::from(factor)).unwrap_or(rate);
    let expected = (request.duration * rate.fps().as_f64()).max(1.0);
    let end = request.start + request.duration;
    let partial_video = request.target.with_extension("part.mp4");

    let start = Rational::approximate(request.start).unwrap_or(Rational::ZERO);
    let options = DecodeOptions::default().in_software().threaded(2).starting_at(start);
    let mut decoder = Decoder::open(&request.media_path, &options).map_err(|error| error.to_string())?;
    let mut encoder = Encoder::create(&partial_video, width, height, out_rate, &options_for())
        .map_err(|error| error.to_string())?;
    let mut prev: Option<Frame> = None;
    let mut count = 0u64;
    let encoded = (|| -> Result<(), Halt> {
        loop {
            if job.cancelled() {
                return Err(Halt::Cancelled);
            }
            let Some(frame) = decoder.next_frame().map_err(|error| error.to_string())? else {
                break;
            };
            let past = match decoder.position() {
                Some(at) => at.as_f64() >= end,
                None => count as f64 >= expected,
            };
            if past {
                break;
            }
            let frame = crate::enhance::crop(&frame, width, height);
            if let Some(before) = prev.replace(frame) {
                let current = prev.as_ref().expect("just set");
                encoder.write_frame(&before).map_err(|error| error.to_string())?;
                for step in 1..factor {
                    let t = step as f32 / factor as f32;
                    encoder
                        .write_frame(&blend(&before, current, t))
                        .map_err(|error| error.to_string())?;
                }
            }
            count += 1;
            progress((count as f64 / expected).min(0.98) as f32);
        }
        if let Some(last) = prev {
            encoder.write_frame(&last).map_err(|error| error.to_string())?;
        } else {
            return Err("the span holds no frames".into());
        }
        encoder.finish().map_err(|error| error.to_string())?;
        Ok(())
    })();
    if let Err(error) = encoded {
        let _ = std::fs::remove_file(&partial_video);
        return Err(error);
    }

    if info.audio.is_none() {
        return land(&partial_video, &request.target, Ok(())).map_err(Halt::from);
    }
    let partial_audio = request.target.with_extension("part.m4a");
    let partial_muxed = request.target.with_extension("muxed.part.mp4");
    let muxed = mix_to_file(&[span_clip(request)], request.duration, &partial_audio)
        .and_then(|()| mux(&partial_video, &partial_audio, &partial_muxed))
        .map_err(|error| error.to_string());
    let _ = std::fs::remove_file(&partial_video);
    let _ = std::fs::remove_file(&partial_audio);
    land(&partial_muxed, &request.target, muxed).map_err(Halt::from)
}

/// The copy the timeline reads: near-lossless, on the machine's encoder.
fn options_for() -> EncodeOptions {
    EncodeOptions {
        codec: VideoCodec::H264,
        preset: "medium".to_owned(),
        crf: concat_media::KEEP_CRF,
        rate_mode: RateMode::Vbr,
        bitrate_kbps: 0,
        ten_bit: false,
        color_range: concat_media::ColorRange::Limited,
        hardware: true,
        threads: 2,
        software_only: false,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_blend_at_half_is_the_middle() {
        let a = Frame::from_rgba(1, 1, vec![0, 100, 200, 255]).expect("frame");
        let b = Frame::from_rgba(1, 1, vec![200, 100, 0, 255]).expect("frame");
        let mid = blend(&a, &b, 0.5);
        let px = mid.pixel(0, 0).expect("pixel");
        assert!((i32::from(px[0]) - 100).abs() <= 1, "{px:?}");
        assert!((i32::from(px[2]) - 100).abs() <= 1, "{px:?}");
        assert_eq!(px[3], 255);
    }
}
