package com.example.ui.screens

import android.widget.Toast
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.labs.CyberLabCatalog
import com.example.labs.CyberLabDefinition
import com.example.labs.CyberLabEngine
import com.example.labs.FirewallRule
import com.example.labs.LabKind
import com.example.labs.SimulatedPacket
import com.example.ui.AurionViewModel
import com.example.ui.components.AurionGlassCard
import com.example.ui.components.AurionOutlinedActionButton
import com.example.ui.components.AurionPrimaryButton
import com.example.ui.components.MistakeCorrectionCard
import com.example.ui.theme.CyberAmber
import com.example.ui.theme.CyberCrimson
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.MetallicSilver
import com.example.ui.theme.MetallicSilverDim
import com.example.ui.theme.MonoFontFamily

@Composable
fun PracticalLabsScreen(
    viewModel: AurionViewModel,
    initialLabId: String? = null,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val progressList by viewModel.progressList.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var activeLab by remember {
        mutableStateOf(
            initialLabId?.let { id -> CyberLabCatalog.allLabs.firstOrNull { it.id == id } }
        )
    }

    val categories = listOf("All", "Systems", "Networking", "Identity", "Cryptography", "AppSec", "Defense", "SOC / DFIR", "Challenge")

    if (activeLab == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                    }
                }
                Column {
                    Text("Practical Cyber Labs", style = MaterialTheme.typography.headlineMedium, color = MetallicSilver)
                    Text("14 isolated offline simulators • Fictional data only", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val filtered = CyberLabCatalog.allLabs.filter {
                selectedCategory == "All" || it.category == selectedCategory
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filtered.forEach { lab ->
                    val completed = progressList.any { it.itemId == lab.id && it.itemType == "LAB" && it.completed }
                    AurionGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lab_card_${lab.id}"),
                        accentColor = if (completed) CyberEmerald else ElectricBlue,
                        onClick = {
                            viewModel.resetMistakeCheck()
                            activeLab = lab
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lab.category, style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                                Spacer(Modifier.height(3.dp))
                                Text(lab.title, style = MaterialTheme.typography.titleMedium, color = MetallicSilver)
                                Spacer(Modifier.height(3.dp))
                                Text(lab.description, style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
                            }
                            Icon(
                                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.Science,
                                contentDescription = lab.title,
                                tint = if (completed) CyberEmerald else ElectricBlueBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    } else {
        LabDetailWorkspace(
            lab = activeLab!!,
            isBookmarked = bookmarks.any { it.itemId == activeLab!!.id && it.itemType == "LAB" },
            viewModel = viewModel,
            onBack = {
                viewModel.resetMistakeCheck()
                activeLab = null
            }
        )
    }
}

@Composable
private fun LabDetailWorkspace(
    lab: CyberLabDefinition,
    isBookmarked: Boolean,
    viewModel: AurionViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mistakeState by viewModel.mistakeCheckState.collectAsStateWithLifecycle()
    var studentAnswer by remember(lab.id) { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MetallicSilver)
                }
                Column {
                    Text(lab.title, style = MaterialTheme.typography.titleLarge, color = MetallicSilver)
                    Text("Isolated Sandbox • ${lab.category}", style = MaterialTheme.typography.labelSmall, color = ElectricBlueBright)
                }
            }
            IconButton(onClick = { viewModel.toggleBookmark(lab.id, "LAB", lab.title, lab.category) }) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmark Lab",
                    tint = ElectricBlueBright
                )
            }
        }

        // Interactive Simulator Body
        when (lab.kind) {
            LabKind.LINUX_TERMINAL -> LinuxSimulatorPanel()
            LabKind.NETWORK_SIM -> NetworkSimulatorPanel()
            LabKind.DNS_SIM -> DnsSimulatorPanel()
            LabKind.PASSWORD_ANALYZER -> PasswordAnalyzerPanel()
            LabKind.CRYPTO_PLAYGROUND -> CryptoPlaygroundPanel()
            LabKind.SQLI_DEFENSE -> SqliDefensePanel()
            LabKind.XSS_DEFENSE -> XssDefensePanel()
            LabKind.SECURE_CODING -> SecureCodingPanel()
            LabKind.FIREWALL_SIM -> FirewallSimulatorPanel()
            LabKind.LOG_ANALYSIS -> LogAnalysisPanel()
            LabKind.FORENSICS_SIM -> ForensicsSimPanel()
            LabKind.INCIDENT_RESPONSE -> IncidentResponsePanel()
            LabKind.API_SECURITY -> ApiSecurityPanel()
            LabKind.DEFENSIVE_CTF -> DefensiveCtfPanel(
                onFlagSolved = {
                    viewModel.completeLessonOrLab(lab.id, "LAB", 100)
                    Toast.makeText(context, "CTF Flag Verified! +75 XP", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Lab Challenge & Automatic Mistake Correction
        AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricBlue) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = ElectricBlueBright)
                Text("Lab Defense Check (Auto Mistake Correction)", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
            }
            Spacer(Modifier.height(6.dp))
            Text(lab.challengeQuestion, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = studentAnswer,
                onValueChange = { studentAnswer = it },
                label = { Text("Enter your analysis / answer") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AurionPrimaryButton(
                    text = "Evaluate & Complete Lab",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        viewModel.evaluateStudentMistake(
                            topic = lab.title,
                            question = lab.challengeQuestion,
                            expectedConcept = lab.expectedConcept,
                            studentAnswer = studentAnswer,
                            itemIdForProgress = lab.id,
                            itemTypeForProgress = "LAB",
                            speakFeedback = true
                        )
                    }
                )
            }
        }

        MistakeCorrectionCard(
            state = mistakeState,
            onSpeak = { viewModel.speakText(it) },
            onRetry = {
                studentAnswer = ""
                viewModel.resetMistakeCheck()
            }
        )

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LinuxSimulatorPanel() {
    var cwd by remember { mutableStateOf("/home/student") }
    var command by remember { mutableStateOf("grep Failed /var/log/auth_sim.log") }
    var output by remember { mutableStateOf("Type 'help' or run 'cat readme.txt' to begin.") }

    AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberEmerald) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Terminal, contentDescription = null, tint = CyberEmerald)
            Text("Sandbox Shell ($cwd)", style = MaterialTheme.typography.titleSmall, color = CyberEmerald)
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            color = androidx.compose.ui.graphics.Color(0xFF030508),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = output,
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = CyberEmerald,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = command,
                onValueChange = { command = it },
                label = { Text("Linux command") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            AurionPrimaryButton(
                text = "Run",
                icon = Icons.Rounded.PlayArrow,
                onClick = {
                    if (command.trim().equals("clear", ignoreCase = true)) {
                        output = ""
                    } else {
                        val (nextDir, res) = CyberLabEngine.runLinuxCommand(command, cwd)
                        cwd = nextDir
                        output = "$ $command\n$res"
                    }
                }
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("ls -la", "cat readme.txt", "grep Failed /var/log/auth_sim.log", "chmod 600 ~/.ssh/id_sim", "ss").forEach { preset ->
                FilterChip(selected = false, onClick = { command = preset }, label = { Text(preset) })
            }
        }
    }
}

@Composable
private fun NetworkSimulatorPanel() {
    var cmd by remember { mutableStateOf("subnet 192.168.10.0/24") }
    var output by remember { mutableStateOf(CyberLabEngine.calculateSubnet("192.168.10.0/24")) }

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Network & CIDR Simulator", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(output, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = MetallicSilver, modifier = Modifier.padding(12.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = cmd, onValueChange = { cmd = it }, label = { Text("Command") }, singleLine = true, modifier = Modifier.weight(1f))
            AurionPrimaryButton(text = "Exec", onClick = { output = CyberLabEngine.runNetworkCommand(cmd) })
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ping api.aurion-lab.internal", "traceroute api.aurion-lab.internal", "arp", "subnet 10.20.0.0/26").forEach { p ->
                FilterChip(selected = false, onClick = { cmd = p; output = CyberLabEngine.runNetworkCommand(p) }, label = { Text(p) })
            }
        }
    }
}

@Composable
private fun DnsSimulatorPanel() {
    var domain by remember { mutableStateOf("aurion-lab.internal") }
    var recType by remember { mutableStateOf("TXT") }
    var output by remember { mutableStateOf(CyberLabEngine.runDnsLookup("aurion-lab.internal", "TXT")) }

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("DNS & DNSSEC Resolver (Fictional Zone)", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = domain, onValueChange = { domain = it }, label = { Text("Domain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("A", "AAAA", "MX", "TXT").forEach { t ->
                FilterChip(selected = recType == t, onClick = { recType = t; output = CyberLabEngine.runDnsLookup(domain, t) }, label = { Text(t) })
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(output, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = CyberEmerald, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun PasswordAnalyzerPanel() {
    var pwd by remember { mutableStateOf("Aurion#India2026!") }
    val analysis = remember(pwd) { CyberLabEngine.analyzePassword(pwd) }
    val color = when {
        analysis.scoreOutOf100 >= 80 -> CyberEmerald
        analysis.scoreOutOf100 >= 55 -> CyberAmber
        else -> CyberCrimson
    }

    AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = color) {
        Text("Password Strength & Entropy Analyzer", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = pwd, onValueChange = { pwd = it }, label = { Text("Test sample passphrase (local only)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(progress = { analysis.scoreOutOf100 / 100f }, modifier = Modifier.fillMaxWidth().height(8.dp), color = color)
        Spacer(Modifier.height(8.dp))
        Text("Strength: ${analysis.label} (${analysis.scoreOutOf100}/100) • Entropy: ${String.format(Locale.US, "%.1f", analysis.entropyBits)} bits", style = MaterialTheme.typography.labelLarge, color = color)
        Text("Estimated Crack Time: ${analysis.estimatedCrackTime}", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
        analysis.recommendations.forEach { rec ->
            Text("• $rec", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
        }
    }
}

@Composable
private fun CryptoPlaygroundPanel() {
    var plaintext by remember { mutableStateOf("LEARN. DEFEND. PROTECT.") }
    val sha = remember(plaintext) { CyberLabEngine.sha256Hex(plaintext) }
    val b64 = remember(plaintext) { CyberLabEngine.base64Encode(plaintext) }
    val caesar = remember(plaintext) { CyberLabEngine.caesarCipher(plaintext, 5) }
    var aesOutput by remember { mutableStateOf<Pair<String, String>?>(null) }

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Cryptography Playground", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = plaintext, onValueChange = { plaintext = it }, label = { Text("Input text") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text("SHA-256 (One-Way):", style = MaterialTheme.typography.labelMedium, color = CyberEmerald)
        Text(sha, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
        Spacer(Modifier.height(6.dp))
        Text("Base64 (Encoding — NOT encryption):", style = MaterialTheme.typography.labelMedium, color = CyberAmber)
        Text(b64, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
        Spacer(Modifier.height(6.dp))
        Text("Caesar Shift (+5):", style = MaterialTheme.typography.labelMedium, color = MetallicSilverDim)
        Text(caesar, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
        Spacer(Modifier.height(10.dp))
        AurionOutlinedActionButton(
            text = "Encrypt with AES-128-GCM",
            onClick = { aesOutput = CyberLabEngine.aesGcmDemo(plaintext) },
            modifier = Modifier.fillMaxWidth()
        )
        aesOutput?.let { (iv, ct) ->
            Spacer(Modifier.height(8.dp))
            Text("Random 96-bit IV: $iv\nCiphertext+AuthTag: $ct", fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
        }
    }
}

@Composable
private fun SqliDefensePanel() {
    var payload by remember { mutableStateOf("' OR '1'='1") }
    var useParameterized by remember { mutableStateOf(true) }

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("SQL Injection Prevention Simulator", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(if (useParameterized) "Mode: Safe PreparedStatement" else "Mode: Vulnerable Concatenation", color = if (useParameterized) CyberEmerald else CyberCrimson, fontWeight = FontWeight.Bold)
            Switch(checked = useParameterized, onCheckedChange = { useParameterized = it })
        }
        OutlinedTextField(value = payload, onValueChange = { payload = it }, label = { Text("Simulated username input") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        val preview = if (useParameterized) {
            "SQL Template: SELECT id, name FROM learners WHERE email = ?\nBound Literal Parameter[1]: \"$payload\"\nResult: 0 rows returned (Injection neutralized!)"
        } else {
            "Concatenated SQL: SELECT id, name FROM learners WHERE email = '$payload'\nResult: Condition always evaluates TRUE — leaks all fictional rows!"
        }
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(preview, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodySmall, color = if (useParameterized) CyberEmerald else CyberCrimson, modifier = Modifier.padding(12.dp))
        }
    }
}

@Composable
private fun XssDefensePanel() {
    var comment by remember { mutableStateOf("<script>alert('XSS')</script>") }
    var encodeOutput by remember { mutableStateOf(true) }
    val escaped = comment.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("XSS Prevention Simulator", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(if (encodeOutput) "HTML Output Encoding + CSP: ON" else "Raw Unescaped DOM: VULNERABLE", color = if (encodeOutput) CyberEmerald else CyberCrimson, fontWeight = FontWeight.Bold)
            Switch(checked = encodeOutput, onCheckedChange = { encodeOutput = it })
        }
        OutlinedTextField(value = comment, onValueChange = { comment = it }, label = { Text("Simulated comment text") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = if (encodeOutput) "Rendered Safe DOM: $escaped\nBrowser executes: Nothing (rendered as literal text)." else "Unsafe innerHTML: $comment\nBrowser alert: Script tag would execute in victim session!",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = if (encodeOutput) CyberEmerald else CyberCrimson,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun SecureCodingPanel() {
    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Secure Code Review Snippet", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = """
                    // Vulnerable Backend Handler
                    fun getOrder(userId: String): Order {
                      val query = "SELECT * FROM orders WHERE id=" + userId
                      return db.rawQuery(query)
                    }
                """.trimIndent(),
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = CyberAmber,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("Identify the two vulnerabilities in the box below to earn credit.", style = MaterialTheme.typography.bodySmall, color = MetallicSilverDim)
    }
}

@Composable
private fun FirewallSimulatorPanel() {
    var allowHttps by remember { mutableStateOf(true) }
    var restrictSshToVpn by remember { mutableStateOf(true) }
    val rules = remember(allowHttps, restrictSshToVpn) {
        buildList {
            if (allowHttps) add(FirewallRule(1, "ALLOW", "TCP", 443, "0.0.0.0/0"))
            if (restrictSshToVpn) add(FirewallRule(2, "ALLOW", "TCP", 22, "10.0.0.0/8"))
            else add(FirewallRule(2, "ALLOW", "TCP", 22, "0.0.0.0/0"))
            add(FirewallRule(3, "DENY", "ANY", 0, "0.0.0.0/0"))
        }
    }
    val packets = listOf(
        SimulatedPacket("203.0.113.9", "TCP", 443, "Public HTTPS web request"),
        SimulatedPacket("203.0.113.9", "TCP", 22, "Public SSH brute-force attempt"),
        SimulatedPacket("10.12.4.8", "TCP", 22, "Admin VPN SSH session"),
        SimulatedPacket("198.51.100.4", "TCP", 3306, "External MySQL probe")
    )

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Stateful Firewall Rule Simulator", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Allow TCP 443 (HTTPS)", color = MetallicSilver)
            Switch(checked = allowHttps, onCheckedChange = { allowHttps = it })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Restrict SSH (22) to 10.0.0.0/8", color = MetallicSilver)
            Switch(checked = restrictSshToVpn, onCheckedChange = { restrictSshToVpn = it })
        }
        Spacer(Modifier.height(8.dp))
        packets.forEach { pkt ->
            val verdict = CyberLabEngine.evaluatePacket(pkt, rules)
            val ok = (pkt.dstPort == 443 && verdict.startsWith("ALLOW")) ||
                (pkt.srcIp.startsWith("203.") && pkt.dstPort == 22 && verdict.startsWith("DENY")) ||
                (pkt.srcIp.startsWith("10.") && pkt.dstPort == 22 && verdict.startsWith("ALLOW")) ||
                (pkt.dstPort == 3306 && verdict.startsWith("DENY"))
            Text(
                text = "${pkt.srcIp} -> :${pkt.dstPort} (${pkt.description})\n  Verdict: $verdict",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) CyberEmerald else CyberCrimson,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun LogAnalysisPanel() {
    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Fictional SIEM Log Telemetry", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = """
                    10:01:12 198.51.100.77 GET /index.html 200
                    10:01:15 203.0.113.88 GET /download?file=../../etc/passwd 403
                    10:01:18 203.0.113.88 POST /api/login 401 (attempt 14)
                """.trimIndent(),
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = CyberAmber,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun ForensicsSimPanel() {
    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("Digital Forensics Evidence Inspector", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Artifact: invoice.pdf\nSHA-256: 9a4f88c2...e19b\nFirst 4 Hex Bytes (Magic): 4D 5A 90 00 (MZ Header)\nExpected PDF Magic: 25 50 44 46 (%PDF)",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = CyberAmber,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun IncidentResponsePanel() {
    val phases = listOf("1. Preparation", "2. Identification", "3. Containment", "4. Eradication", "5. Recovery", "6. Lessons Learned")
    var activePhase by remember { mutableIntStateOf(0) }

    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("NIST PICERL Incident Response Drill", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            phases.forEachIndexed { idx, p ->
                FilterChip(selected = activePhase == idx, onClick = { activePhase = idx }, label = { Text(p) })
            }
        }
        Spacer(Modifier.height(8.dp))
        val detail = when (activePhase) {
            0 -> "Verify playbooks, immutable backups, and SIEM alert thresholds before any incident."
            1 -> "Confirm unauthorized API token usage from anomalous IP ranges."
            2 -> "Immediately revoke leaked tokens and isolate affected service containers without wiping forensic logs."
            3 -> "Remove hardcoded credential leak from pipeline and patch the misconfigured endpoint."
            4 -> "Deploy rotated keys via Secret Manager and monitor telemetry for recurrence."
            else -> "Document timeline, root cause, and automated secret-scanning CI gates."
        }
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MetallicSilver)
    }
}

@Composable
private fun ApiSecurityPanel() {
    AurionGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text("JWT & API Authorization Inspector", style = MaterialTheme.typography.titleSmall, color = ElectricBlueBright)
        Spacer(Modifier.height(8.dp))
        Surface(color = androidx.compose.ui.graphics.Color(0xFF030508), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Decoded Header: {\"alg\": \"none\", \"typ\": \"JWT\"}\nDecoded Payload: {\"sub\": \"admin_99\", \"role\": \"superadmin\"}\nSignature: (EMPTY)",
                fontFamily = MonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = CyberCrimson,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun DefensiveCtfPanel(onFlagSolved: () -> Unit) {
    var flagInput by remember { mutableStateOf("") }
    var solved by remember { mutableStateOf(false) }
    val encodedHint = remember { CyberLabEngine.base64Encode("AURION{DEFEND_INDIA_2026}") }

    AurionGlassCard(modifier = Modifier.fillMaxWidth(), accentColor = CyberEmerald) {
        Text("Defensive CTF Challenge #1", style = MaterialTheme.typography.titleSmall, color = CyberEmerald)
        Spacer(Modifier.height(6.dp))
        Text("Decode this telemetry token (Base64) to recover the defensive flag:", style = MaterialTheme.typography.bodySmall, color = MetallicSilver)
        Spacer(Modifier.height(6.dp))
        Text(encodedHint, fontFamily = MonoFontFamily, style = MaterialTheme.typography.bodyMedium, color = ElectricBlueBright)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = flagInput,
            onValueChange = { flagInput = it },
            label = { Text("Enter Flag (AURION{...})") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        AurionPrimaryButton(
            text = if (solved) "Flag Verified!" else "Verify Flag",
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (flagInput.trim() == "AURION{DEFEND_INDIA_2026}") {
                    solved = true
                    onFlagSolved()
                }
            }
        )
    }
}
