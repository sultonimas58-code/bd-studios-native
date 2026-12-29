#!/usr/bin/env python3
"""Translates the bd.* interface keys (BD Studios' own menus) into every locale.

    scripts/bd_translate.py            # every locale missing some bd.* key
    scripts/bd_translate.py de ja      # just these

English comes from en.json; Indonesian from id.json, as the model's examples.
A key is never overwritten once written, so a person's fix stays.
"""
import collections
import json
import pathlib
import re
import sys
import concurrent.futures as cf
import time

from openai import OpenAI

ROOT = pathlib.Path(__file__).resolve().parent.parent
LOCALES = ROOT / "src" / "crates" / "concat" / "locales"
MODEL = "gpt-6-luna"
BATCH = 28
PLACEHOLDER = re.compile(r"\{\d+\}")

client = OpenAI()


def keys_of(text: str) -> collections.Counter:
    return collections.Counter(PLACEHOLDER.findall(text))


def translate(code: str, name: str, items: dict[str, str], examples: dict[str, str]) -> dict[str, str]:
    out: dict[str, str] = {}
    sample = "\n".join(f"{k} = {examples[k]}" for k in list(examples)[:12] if k in examples)
    for start in range(0, len(items), BATCH):
        chunk = dict(list(items.items())[start:start + BATCH])
        prompt = (
            f"Translate the values of a JSON object of user-interface strings of a mobile video editor "
            f"from English into {name} ({code}). Keep the keys exactly. Use natural, short UI wording as a "
            f"phone app in {name} would show it. Keep every placeholder like {{0}} or {{1}} exactly once. "
            f"Keep product and technology names as they are: BD Studios, BD Studios Apps, BD Apps, Bang D’Jack, "
            f"Real-ESRGAN ×4, Whisper, Parakeet, RVM, IS-Net, SlimSAM, Instagram, and the font names "
            f"(Inter, Montserrat, Space Grotesk, Archivo Black, Bebas Neue, Anton, DM Serif, Abril Fatface, "
            f"Bangers, Marker, Pacifico, Lobster, Staatliches, Black Ops). Never leave a value in English. "
            f"Return only the JSON object.\n\n"
            f"Earlier keys in English and Indonesian, for reference of the product's voice:\n{sample}\n\n"
            f"Translate:\n{json.dumps(chunk, ensure_ascii=False)}"
        )
        for attempt in range(3):
            resp = client.chat.completions.create(
                model=MODEL,
                messages=[{"role": "system", "content": "You translate user-interface strings precisely. Output JSON only."},
                          {"role": "user", "content": prompt}],
                max_completion_tokens=4000,
                response_format={"type": "json_object"},
            )
            if not resp.choices:
                time.sleep(3 * (attempt + 1))
                continue
            text = resp.choices[0].message.content or ""
            text = text[text.find("{"):text.rfind("}") + 1]
            try:
                got = json.loads(text)
            except json.JSONDecodeError:
                continue
            good = {}
            for k, v in chunk.items():
                t = got.get(k)
                if isinstance(t, str) and t.strip() and keys_of(t) == keys_of(v):
                    good[k] = t.strip()
            if len(good) >= len(chunk) * 0.9:
                out.update(good)
                break
        print(f"  {code}: {len(out)}/{len(items)}", flush=True)
    return out


def main() -> int:
    en = json.load(open(LOCALES / "en.json"))
    idn = json.load(open(LOCALES / "id.json"))
    wanted = sys.argv[1:]
    jobs = []
    for path in sorted(LOCALES.glob("*.json")):
        code = path.stem
        if code in ("en", "id") or (wanted and code not in wanted):
            continue
        data = json.load(open(path), object_pairs_hook=collections.OrderedDict)
        missing = {k: v for k, v in en.items() if k.startswith("bd.") and not data.get(k)}
        if not missing:
            print(f"{code}: complete")
            continue
        jobs.append((path, code, data["_"]["name"], missing))
    def run(job):
        path, code, name, missing = job
        try:
            got = translate(code, name, missing, {k: idn.get(k, en[k]) for k in missing})
        except Exception as error:
            print(f"{code}: failed: {error}")
            return
        data = json.load(open(path), object_pairs_hook=collections.OrderedDict)
        meta = data.pop("_")
        data.update(got)
        body = {"_": meta, **{k: data[k] for k in sorted(data)}}
        path.write_text(json.dumps(body, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"{code}: wrote {len(got)}/{len(missing)}", flush=True)
    with cf.ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(run, jobs))
    return 0


if __name__ == "__main__":
    sys.exit(main())
