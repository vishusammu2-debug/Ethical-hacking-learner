package com.example.labs

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.log2
import kotlin.math.pow

data class PasswordAnalysisResult(
    val scoreOutOf100: Int,
    val label: String,
    val entropyBits: Double,
    val estimatedCrackTime: String,
    val recommendations: List<String>
)

data class FirewallRule(
    val id: Int,
    val action: String, // "ALLOW" or "DENY"
    val protocol: String, // "TCP", "UDP", "ANY"
    val port: Int, // 0 means ANY
    val sourceCidr: String // "0.0.0.0/0" or "10.0.0.0/8" or exact IP
)

data class SimulatedPacket(
    val srcIp: String,
    val protocol: String,
    val dstPort: Int,
    val description: String
)

object CyberLabEngine {

    // 1. Isolated Linux Sandbox
    private val virtualFiles = mutableMapOf(
        "/home/student/readme.txt" to "Welcome to AURION Isolated Linux Lab.\nMission: Inspect /var/log/auth_sim.log for brute-force IP and check ~/.ssh/id_sim permissions.",
        "/home/student/.ssh/id_sim" to "-----SIMULATED PRIVATE KEY (FICTIONAL LAB ONLY)-----\nPermission should be 600.",
        "/etc/ssh/sshd_config" to "Port 22\nPermitRootLogin no\nPasswordAuthentication no\nPubkeyAuthentication yes",
        "/var/log/auth_sim.log" to "Dec 13 09:10:02 aurion-node sshd[410]: Failed password for invalid user admin from 203.0.113.45 port 55102\nDec 13 09:10:05 aurion-node sshd[410]: Failed password for invalid user admin from 203.0.113.45 port 55108\nDec 13 09:12:11 aurion-node sshd[412]: Accepted publickey for student from 10.10.2.15 port 49120"
    )
    private val filePerms = mutableMapOf(
        "/home/student/.ssh/id_sim" to "0644"
    )

    fun runLinuxCommand(rawCommand: String, currentDir: String): Pair<String, String> {
        val parts = rawCommand.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return currentDir to ""
        val cmd = parts[0].lowercase()
        val arg1 = parts.getOrNull(1).orEmpty()

        return when (cmd) {
            "help" -> currentDir to "Available commands: help, pwd, ls, cd <dir>, cat <file>, grep <term> <file>, chmod 600 <file>, whoami, id, ps, ss, clear"
            "pwd" -> currentDir to currentDir
            "whoami" -> currentDir to "student (AURION sandbox)"
            "id" -> currentDir to "uid=1001(student) gid=1001(defenders) groups=1001(defenders)"
            "ps" -> currentDir to "  PID TTY      CMD\n    1 ?        systemd\n  412 ?        sshd -D\n  884 pts/0    aurion-sh"
            "ss" -> currentDir to "Netid State  Local Address:Port\ntcp   LISTEN 0.0.0.0:22 (sshd)\ntcp   LISTEN 127.0.0.1:5432 (postgres-local)"
            "ls" -> {
                val target = resolvePath(currentDir, arg1.ifBlank { "." })
                val entries = when (target) {
                    "/home/student" -> listOf("readme.txt", ".ssh/")
                    "/home/student/.ssh" -> listOf("id_sim (perm=${filePerms["/home/student/.ssh/id_sim"]})")
                    "/etc/ssh" -> listOf("sshd_config")
                    "/var/log" -> listOf("auth_sim.log")
                    "/" -> listOf("home/", "etc/", "var/")
                    else -> emptyList()
                }
                currentDir to if (entries.isEmpty()) "ls: cannot access '$target': No such directory in sandbox" else entries.joinToString("  ")
            }
            "cd" -> {
                val target = resolvePath(currentDir, arg1.ifBlank { "/home/student" })
                val validDirs = setOf("/", "/home", "/home/student", "/home/student/.ssh", "/etc", "/etc/ssh", "/var", "/var/log")
                if (target in validDirs) target to "" else currentDir to "cd: $target: No such directory in sandbox"
            }
            "cat" -> {
                if (arg1.isBlank()) currentDir to "Usage: cat <file>"
                else {
                    val path = resolvePath(currentDir, arg1)
                    currentDir to (virtualFiles[path] ?: "cat: $path: File not found in sandbox")
                }
            }
            "grep" -> {
                val term = arg1
                val fileArg = parts.getOrNull(2).orEmpty()
                if (term.isBlank() || fileArg.isBlank()) currentDir to "Usage: grep <term> <file>"
                else {
                    val path = resolvePath(currentDir, fileArg)
                    val content = virtualFiles[path] ?: return currentDir to "grep: $path: No such file"
                    val matched = content.lines().filter { it.contains(term, ignoreCase = true) }
                    currentDir to if (matched.isEmpty()) "(no matches)" else matched.joinToString("\n")
                }
            }
            "chmod" -> {
                val mode = arg1
                val fileArg = parts.getOrNull(2).orEmpty()
                val path = resolvePath(currentDir, fileArg)
                if (mode.matches(Regex("[0-7]{3,4}")) && virtualFiles.containsKey(path)) {
                    filePerms[path] = mode.padStart(4, '0')
                    currentDir to "Updated permissions on $path to $mode"
                } else {
                    currentDir to "Usage: chmod 600 ~/.ssh/id_sim"
                }
            }
            else -> currentDir to "Command '$cmd' is not enabled in this isolated defensive sandbox. Type 'help'."
        }
    }

    private fun resolvePath(cwd: String, input: String): String {
        val expanded = input.replace("~", "/home/student")
        val raw = if (expanded.startsWith("/")) expanded else if (cwd == "/") "/$expanded" else "$cwd/$expanded"
        val stack = ArrayDeque<String>()
        raw.split("/").forEach { seg ->
            when (seg) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeLast()
                else -> stack.addLast(seg)
            }
        }
        return "/" + stack.joinToString("/")
    }

    // 2. Networking & Subnet Calculator
    fun runNetworkCommand(command: String): String {
        val parts = command.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (parts.isEmpty()) return "Enter: ping <host>, traceroute <host>, subnet 192.168.1.0/24, or arp"
        return when (parts[0].lowercase()) {
            "ping" -> {
                val target = parts.getOrNull(1) ?: "gateway.aurion-lab.internal"
                "PING $target (10.20.0.1) 56 bytes (SIMULATED):\n64 bytes from 10.20.0.1: icmp_seq=1 ttl=64 time=1.2 ms\n64 bytes from 10.20.0.1: icmp_seq=2 ttl=64 time=1.1 ms\n2 packets transmitted, 2 received, 0% packet loss"
            }
            "traceroute" -> {
                val target = parts.getOrNull(1) ?: "api.aurion-lab.internal"
                "traceroute to $target (10.20.4.15), 30 hops max (SIMULATED):\n 1  lan-gateway (192.168.10.1)  0.8 ms\n 2  fw-perimeter (10.20.0.1)  1.9 ms\n 3  api.aurion-lab.internal (10.20.4.15)  2.4 ms"
            }
            "arp" -> "Address          HWtype  HWaddress           Iface\n192.168.10.1     ether   02:42:ac:11:00:01   eth0\n192.168.10.25    ether   02:42:ac:11:00:19   eth0"
            "subnet" -> calculateSubnet(parts.getOrNull(1).orEmpty())
            else -> "Supported: ping <host>, traceroute <host>, arp, subnet <ip/prefix>"
        }
    }

    fun calculateSubnet(cidr: String): String {
        val match = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})/(\\d{1,2})$").matchEntire(cidr.trim())
            ?: return "Invalid CIDR format. Example: 192.168.10.0/24"
        val octets = (1..4).map { match.groupValues[it].toInt() }
        val prefix = match.groupValues[5].toInt()
        if (octets.any { it !in 0..255 } || prefix !in 0..32) {
            return "IP octets must be 0-255 and prefix 0-32."
        }
        val ipInt = (octets[0] shl 24) or (octets[1] shl 16) or (octets[2] shl 8) or octets[3]
        val mask = if (prefix == 0) 0 else (-1 shl (32 - prefix))
        val network = ipInt and mask
        val broadcast = network or mask.inv()
        val totalAddrs = 2.0.pow(32 - prefix).toLong()
        val usableHosts = if (prefix >= 31) totalAddrs else (totalAddrs - 2).coerceAtLeast(0L)
        return """
            CIDR: $cidr
            Network Address: ${intToIp(network)}
            Subnet Mask: ${intToIp(mask)}
            Broadcast Address: ${intToIp(broadcast)}
            Usable Host IPs: $usableHosts
        """.trimIndent()
    }

    private fun intToIp(ip: Int): String =
        "${(ip ushr 24) and 0xFF}.${(ip ushr 16) and 0xFF}.${(ip ushr 8) and 0xFF}.${ip and 0xFF}"

    // 3. DNS Simulator (Fictional internal zone)
    fun runDnsLookup(domain: String, recordType: String): String {
        val d = domain.trim().lowercase().ifBlank { "aurion-lab.internal" }
        val t = recordType.trim().uppercase().ifBlank { "A" }
        return when (t) {
            "A" -> ";; QUESTION: $d. IN A\n;; ANSWER: $d. 300 IN A 10.20.4.15\n;; DNSSEC: RRSIG VALID (AD flag set)"
            "AAAA" -> ";; QUESTION: $d. IN AAAA\n;; ANSWER: $d. 300 IN AAAA fd00:aurion::15\n;; DNSSEC: RRSIG VALID"
            "MX" -> ";; QUESTION: $d. IN MX\n;; ANSWER: $d. 600 IN MX 10 mail.$d."
            "TXT" -> ";; QUESTION: $d. IN TXT\n;; ANSWER: $d. 300 IN TXT \"v=spf1 include:_spf.$d -all\"\n;; DMARC: \"v=DMARC1; p=reject; rua=mailto:soc@$d\""
            else -> "Supported record types: A, AAAA, MX, TXT"
        }
    }

    // 4. Password Strength Analyzer
    fun analyzePassword(password: String): PasswordAnalysisResult {
        if (password.isEmpty()) {
            return PasswordAnalysisResult(0, "Empty", 0.0, "Instant", listOf("Enter a password to evaluate."))
        }
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var charset = 0
        if (hasLower) charset += 26
        if (hasUpper) charset += 26
        if (hasDigit) charset += 10
        if (hasSymbol) charset += 32

        val entropy = password.length * log2(charset.coerceAtLeast(1).toDouble())
        val recs = mutableListOf<String>()
        if (password.length < 12) recs.add("Use at least 12-16 characters (length matters most per NIST SP 800-63B).")
        if (!hasUpper || !hasLower) recs.add("Mix uppercase and lowercase letters.")
        if (!hasDigit) recs.add("Include digits not tied to birth years.")
        if (!hasSymbol) recs.add("Add symbols or use a 4-word random passphrase.")
        val common = listOf("password", "123456", "qwerty", "admin", "india123", "welcome")
        var penalty = 0
        if (common.any { password.lowercase().contains(it) }) {
            recs.add("Avoid common dictionary words or predictable sequences.")
            penalty = 35
        }

        val rawScore = ((entropy / 85.0) * 100.0).toInt().coerceIn(5, 100)
        val finalScore = (rawScore - penalty).coerceIn(5, 100)
        val label = when {
            finalScore >= 80 -> "Strong"
            finalScore >= 55 -> "Moderate"
            finalScore >= 30 -> "Weak"
            else -> "Critical Risk"
        }
        val crackTime = when {
            entropy < 35 -> "Seconds (GPU brute-force)"
            entropy < 55 -> "Hours to Days"
            entropy < 75 -> "Years"
            else -> "Centuries (with Argon2id hashing)"
        }
        return PasswordAnalysisResult(finalScore, label, entropy, crackTime, recs.ifEmpty { listOf("Great length and character diversity!") })
    }

    // 5. Cryptography Playground
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun base64Encode(input: String): String =
        encodeBase64(input.toByteArray(Charsets.UTF_8))

    private fun encodeBase64(bytes: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2

            sb.append(alphabet[(triple ushr 18) and 0x3F])
            sb.append(alphabet[(triple ushr 12) and 0x3F])
            sb.append(if (hasB1) alphabet[(triple ushr 6) and 0x3F] else '=')
            sb.append(if (hasB2) alphabet[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun caesarCipher(input: String, shift: Int): String {
        val s = ((shift % 26) + 26) % 26
        return input.map { ch ->
            when (ch) {
                in 'a'..'z' -> ('a' + (ch - 'a' + s) % 26)
                in 'A'..'Z' -> ('A' + (ch - 'A' + s) % 26)
                else -> ch
            }
        }.joinToString("")
    }

    fun aesGcmDemo(plaintext: String): Pair<String, String> {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(128) }
        val key = keyGen.generateKey()
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val ivB64 = encodeBase64(iv)
        val ctB64 = encodeBase64(encrypted)
        return ivB64 to ctB64
    }

    // 6. Firewall Rule Evaluator
    fun evaluatePacket(packet: SimulatedPacket, rules: List<FirewallRule>): String {
        for (rule in rules) {
            val protoMatch = rule.protocol == "ANY" || rule.protocol.equals(packet.protocol, ignoreCase = true)
            val portMatch = rule.port == 0 || rule.port == packet.dstPort
            val ipMatch = rule.sourceCidr == "0.0.0.0/0" ||
                (rule.sourceCidr == "10.0.0.0/8" && packet.srcIp.startsWith("10.")) ||
                rule.sourceCidr == packet.srcIp
            if (protoMatch && portMatch && ipMatch) {
                return "${rule.action} (matched Rule #${rule.id})"
            }
        }
        return "DENY (Implicit Default-Deny)"
    }
}
