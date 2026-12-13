package com.example.labs

enum class LabKind {
    LINUX_TERMINAL,
    NETWORK_SIM,
    DNS_SIM,
    PASSWORD_ANALYZER,
    CRYPTO_PLAYGROUND,
    SQLI_DEFENSE,
    XSS_DEFENSE,
    SECURE_CODING,
    FIREWALL_SIM,
    LOG_ANALYSIS,
    FORENSICS_SIM,
    INCIDENT_RESPONSE,
    API_SECURITY,
    DEFENSIVE_CTF
}

data class CyberLabDefinition(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val kind: LabKind,
    val challengeQuestion: String,
    val expectedConcept: String
)

object CyberLabCatalog {
    val allLabs: List<CyberLabDefinition> = listOf(
        CyberLabDefinition(
            id = "lab_linux",
            title = "Linux Command Simulator",
            category = "Systems",
            description = "Explore an isolated Linux sandbox, inspect auth_sim.log, and lock down SSH key permissions.",
            kind = LabKind.LINUX_TERMINAL,
            challengeQuestion = "After running 'grep Failed /var/log/auth_sim.log', which fictional IP triggered failed SSH attempts and what chmod secures ~/.ssh/id_sim?",
            expectedConcept = "IP 203.0.113.45 had failed logins, and chmod 600 secures ~/.ssh/id_sim so only the owner can read/write it."
        ),
        CyberLabDefinition(
            id = "lab_network",
            title = "Networking & Subnet Simulator",
            category = "Networking",
            description = "Run simulated ping, traceroute, arp, and calculate CIDR network ranges safely.",
            kind = LabKind.NETWORK_SIM,
            challengeQuestion = "How many usable host IPs exist in a 192.168.10.0/24 subnet and why are 2 addresses reserved?",
            expectedConcept = "254 usable hosts because 1 address is the network ID (.0) and 1 is the broadcast address (.255)."
        ),
        CyberLabDefinition(
            id = "lab_dns",
            title = "DNS & DNSSEC Simulator",
            category = "Networking",
            description = "Query A, AAAA, MX, and TXT (SPF/DMARC) records in an isolated fictional zone.",
            kind = LabKind.DNS_SIM,
            challengeQuestion = "How do TXT SPF/DMARC records and DNSSEC protect an organization's domain?",
            expectedConcept = "SPF/DMARC prevent unauthorized email spoofing while DNSSEC cryptographically signs DNS records against cache poisoning."
        ),
        CyberLabDefinition(
            id = "lab_password",
            title = "Password Strength Analyzer",
            category = "Identity",
            description = "Calculate real Shannon/charset entropy bits, crack time, and NIST SP 800-63B guidance.",
            kind = LabKind.PASSWORD_ANALYZER,
            challengeQuestion = "Why does a 16-character random passphrase outperform a short 8-character password with symbols?",
            expectedConcept = "Longer length increases total keyspace exponentially, raising entropy bits far higher than short complex strings."
        ),
        CyberLabDefinition(
            id = "lab_crypto",
            title = "Cryptography Playground",
            category = "Cryptography",
            description = "Test real SHA-256 hashing, Base64 encoding, Caesar shift, and AES-128-GCM authenticated encryption.",
            kind = LabKind.CRYPTO_PLAYGROUND,
            challengeQuestion = "What is the key difference between SHA-256 hashing and AES-GCM encryption?",
            expectedConcept = "SHA-256 is one-way for integrity verification and cannot be decrypted, whereas AES-GCM is two-way authenticated encryption using a secret key and IV."
        ),
        CyberLabDefinition(
            id = "lab_sqli",
            title = "SQL Injection Prevention Lab",
            category = "AppSec",
            description = "Compare vulnerable string-concatenated SQL against parameterized PreparedStatements on a fictional user table.",
            kind = LabKind.SQLI_DEFENSE,
            challengeQuestion = "Why does 'SELECT * FROM users WHERE email = ?' stop `' OR '1'='1` payloads?",
            expectedConcept = "Parameterized placeholders bind the entire input as literal text data, preventing SQL syntax injection."
        ),
        CyberLabDefinition(
            id = "lab_xss",
            title = "XSS Prevention Simulator",
            category = "AppSec",
            description = "Observe how unescaped HTML rendering executes script payloads vs safe HTML output encoding.",
            kind = LabKind.XSS_DEFENSE,
            challengeQuestion = "What happens when '<' and '>' are encoded as '&lt;' and '&gt;' before rendering user comments?",
            expectedConcept = "The browser displays the characters as harmless visible text instead of parsing them as executable HTML or script tags."
        ),
        CyberLabDefinition(
            id = "lab_secure_coding",
            title = "Secure Coding Exercises",
            category = "AppSec",
            description = "Spot insecure patterns in Kotlin/backend snippets and rewrite them safely.",
            kind = LabKind.SECURE_CODING,
            challengeQuestion = "In `val query = \"SELECT * FROM orders WHERE id=\" + userId`, list two flaws and how to fix them.",
            expectedConcept = "1) SQL injection via concatenation—use parameterized queries. 2) Potential BOLA/IDOR—verify authenticated owner UID matches order owner."
        ),
        CyberLabDefinition(
            id = "lab_firewall",
            title = "Firewall Rule Simulator",
            category = "Defense",
            description = "Build ordered ALLOW/DENY rules and test simulated TCP/UDP packets under default-deny.",
            kind = LabKind.FIREWALL_SIM,
            challengeQuestion = "Why should SSH (port 22) be restricted to trusted admin CIDR blocks instead of 0.0.0.0/0?",
            expectedConcept = "Restricting SSH to trusted IPs/VPN blocks public brute-force bots and follows least-privilege network exposure."
        ),
        CyberLabDefinition(
            id = "lab_log_analysis",
            title = "Fictional Log Analysis (SIEM)",
            category = "SOC / DFIR",
            description = "Analyze simulated nginx and auth logs to spot brute-force spikes and path traversal probes.",
            kind = LabKind.LOG_ANALYSIS,
            challengeQuestion = "In a web log showing `GET /download?file=../../etc/passwd 403`, what attack was blocked and what defense stopped it?",
            expectedConcept = "A directory/path traversal attempt was blocked by canonical path validation and strict allowlist/sandbox checks."
        ),
        CyberLabDefinition(
            id = "lab_forensics",
            title = "Digital Forensics Simulation",
            category = "SOC / DFIR",
            description = "Verify SHA-256 evidence integrity and inspect file magic bytes (`25 50 44 46` vs `4D 5A`).",
            kind = LabKind.FORENSICS_SIM,
            challengeQuestion = "A file named `invoice.pdf` starts with hex magic bytes `4D 5A` (MZ). What should the analyst conclude?",
            expectedConcept = "It is a disguised Windows executable masquerading as a PDF; rely on magic bytes rather than file extensions."
        ),
        CyberLabDefinition(
            id = "lab_ir",
            title = "Incident Response Simulator",
            category = "SOC / DFIR",
            description = "Step through a simulated NIST PICERL ransomware/token-leak containment drill.",
            kind = LabKind.INCIDENT_RESPONSE,
            challengeQuestion = "During an active API token leak incident, list the correct order of containment and recovery actions.",
            expectedConcept = "Revoke leaked tokens, isolate affected workload, preserve forensic logs, patch the exposure, rotate secrets, and verify clean recovery."
        ),
        CyberLabDefinition(
            id = "lab_api_sec",
            title = "API Security & JWT Lab",
            category = "AppSec",
            description = "Inspect a fictional JWT Header/Payload/Signature and defend endpoints against BOLA & alg=none.",
            kind = LabKind.API_SECURITY,
            challengeQuestion = "Why must a backend server reject JWT tokens with header `{\"alg\":\"none\"}` and verify the signature against pinned keys?",
            expectedConcept = "Accepting alg=none lets attackers forge arbitrary user claims without a valid cryptographic signature."
        ),
        CyberLabDefinition(
            id = "lab_ctf",
            title = "Defensive CTF Challenges",
            category = "Challenge",
            description = "Solve 3 isolated defensive Capture-The-Flag puzzles to earn the AURION Defender flag.",
            kind = LabKind.DEFENSIVE_CTF,
            challengeQuestion = "Why do defensive CTFs focus on patching root causes and decoding telemetry rather than attacking real sites?",
            expectedConcept = "Defensive CTFs build practical blue-team detection, forensics, and hardening skills safely in isolated puzzles."
        )
    )
}
