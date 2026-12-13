package com.example

import com.example.auth.formatIndianE164
import com.example.auth.isValidIndianMobile
import com.example.data.curriculum.AurionCurriculum
import com.example.labs.CyberLabCatalog
import com.example.labs.CyberLabEngine
import com.example.labs.FirewallRule
import com.example.labs.SimulatedPacket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AurionLogicTest {

    @Test
    fun curriculumAndLabs_haveFullRequestedCoverage() {
        assertEquals(8, AurionCurriculum.tutorSubjects.size)
        assertEquals(14, AurionCurriculum.videoLessons.size)
        assertEquals(14, CyberLabCatalog.allLabs.size)
    }

    @Test
    fun indianMobileValidation_acceptsValidAndRejectsInvalid() {
        assertTrue(isValidIndianMobile("9876543210"))
        assertTrue(isValidIndianMobile("6123456789"))
        assertFalse(isValidIndianMobile("5123456789"))
        assertFalse(isValidIndianMobile("98765"))
        assertEquals("+919876543210", formatIndianE164("9876543210"))
    }

    @Test
    fun linuxSandbox_resolvesDirectoriesAndUpdatesPermissions() {
        val (dirAfterLs, lsOut) = CyberLabEngine.runLinuxCommand("ls", "/home/student")
        assertEquals("/home/student", dirAfterLs)
        assertTrue(lsOut.contains("readme.txt"))

        val (dirAfterCd, _) = CyberLabEngine.runLinuxCommand("cd /var/log", "/home/student")
        assertEquals("/var/log", dirAfterCd)

        val (_, grepOut) = CyberLabEngine.runLinuxCommand("grep Failed /var/log/auth_sim.log", dirAfterCd)
        assertTrue(grepOut.contains("203.0.113.45"))

        val (_, chmodOut) = CyberLabEngine.runLinuxCommand("chmod 600 ~/.ssh/id_sim", "/home/student")
        assertTrue(chmodOut.contains("600"))
    }

    @Test
    fun networkingSubnetAndFirewall_computeExpectedDefensiveResults() {
        val subnet = CyberLabEngine.calculateSubnet("192.168.10.25/24")
        assertTrue(subnet.contains("Network Address: 192.168.10.0"))
        assertTrue(subnet.contains("Broadcast Address: 192.168.10.255"))
        assertTrue(subnet.contains("Usable Host IPs: 254"))

        val dnsTxt = CyberLabEngine.runDnsLookup("aurion-lab.internal", "TXT")
        assertTrue(dnsTxt.contains("DMARC"))

        val rules = listOf(
            FirewallRule(id = 1, action = "ALLOW", protocol = "TCP", port = 443, sourceCidr = "0.0.0.0/0"),
            FirewallRule(id = 2, action = "DENY", protocol = "TCP", port = 22, sourceCidr = "0.0.0.0/0")
        )
        val httpsDecision = CyberLabEngine.evaluatePacket(SimulatedPacket("203.0.113.10", "TCP", 443, "HTTPS"), rules)
        val sshDecision = CyberLabEngine.evaluatePacket(SimulatedPacket("203.0.113.10", "TCP", 22, "SSH"), rules)
        val telnetDecision = CyberLabEngine.evaluatePacket(SimulatedPacket("203.0.113.10", "TCP", 23, "Telnet"), rules)

        assertTrue(httpsDecision.startsWith("ALLOW"))
        assertTrue(sshDecision.startsWith("DENY (matched Rule #2)"))
        assertEquals("DENY (Implicit Default-Deny)", telnetDecision)
    }

    @Test
    fun passwordAndCryptoPlayground_produceDeterministicSecurityOutputs() {
        val weak = CyberLabEngine.analyzePassword("password123")
        val strong = CyberLabEngine.analyzePassword("K9#mP2\$vQx8!zR4w")
        assertTrue(strong.scoreOutOf100 > weak.scoreOutOf100)
        assertTrue(strong.entropyBits > 75.0)

        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            CyberLabEngine.sha256Hex("hello")
        )
        assertEquals("aGVsbG8=", CyberLabEngine.base64Encode("hello"))
        assertEquals("khoor", CyberLabEngine.caesarCipher("hello", 3))

        val (iv, ct) = CyberLabEngine.aesGcmDemo("AURION DEFENDER")
        assertTrue(iv.isNotBlank() && ct.isNotBlank())
    }
}
