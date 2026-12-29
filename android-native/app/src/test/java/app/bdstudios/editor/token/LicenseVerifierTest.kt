// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.token

import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Base64

/** Tokens made by the generator (lib/license.test.js) must verify here. */
class LicenseVerifierTest {
    @Before
    fun useBouncyCastle() {
        LicenseVerifier.verify = { key, message, signature ->
            val signer = Ed25519Signer()
            signer.init(false, Ed25519PublicKeyParameters(key, 0))
            signer.update(message, 0, message.size)
            signer.verifySignature(signature)
        }
    }

    private val fixture = "BD5-eyJ2IjoyLCJ1IjoiMSIsIm4iOiJQYWlqbyIsImEiOjE3OTg1ODg4MDAsImgiOjcyLCJlIjoxNzk4ODQ4MDAwLCJpIjoiQUJDREVGR0gifQ.RWIiHcuiLIZdQTKtAcOjEHyzX-ZJwsuZ17e7VjeVpJas3CaHuXSCykyef_MxYB89U2AxpUHPUIIqaN-w-65aAw"

    @Test
    fun generatorFixtureParses() {
        val license = LicenseVerifier.parse("User 1 / Paijo / $fixture")
        assertEquals("1", license.userNo)
        assertEquals("Paijo", license.userName)
        assertEquals(1798588800L, license.activeAt)
        assertEquals(1798848000L, license.expiresAt)
        assertEquals(72L, license.durationHours)
        assertEquals("ABCDEFGH", license.id)
    }

    @Test
    fun tamperedPayloadIsRefused() {
        val other = fixture.replace("eyJ2IjoyLCJ1IjoiMSIsIm4iOiJQYWlqbyIsImEiOjE3OTg1ODg4MDAsImgiOjcyLCJlIjoxNzk4ODQ4MDAwLCJpIjoiQUJDREVGR0gifQ",
            Base64.getUrlEncoder().withoutPadding().encodeToString("""{"v":2,"u":"1","n":"Paijo","a":1798588800,"h":2400,"e":1807452800,"i":"ABCDEFGH"}""".toByteArray()))
        val e = assertThrows(TokenRejected::class.java) { LicenseVerifier.parse(other) }
        assertEquals(TokenProblem.SIGNATURE, e.problem)
    }

    @Test
    fun garbageIsRefused() {
        assertNotNull(LicenseVerifier.find("  $fixture  "))
        assertThrows(TokenRejected::class.java) { LicenseVerifier.parse("hello") }
        assertEquals(TokenProblem.SIGNATURE, assertThrows(TokenRejected::class.java) { LicenseVerifier.parse("BD5-abc.def") }.problem)
    }
}
