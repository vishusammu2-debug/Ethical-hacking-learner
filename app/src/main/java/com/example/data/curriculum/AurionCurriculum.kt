package com.example.data.curriculum

data class TutorLessonStep(
    val title: String,
    val explanation: String,
    val diagramNodes: List<String>,
    val keyTakeaway: String
)

data class TutorSubject(
    val id: String,
    val title: String,
    val subtitle: String,
    val steps: List<TutorLessonStep>,
    val checkQuestion: String,
    val expectedConcept: String
)

data class VideoChapter(
    val title: String,
    val timestampMs: Long,
    val durationLabel: String
)

data class VideoCaption(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class OfflineQuizItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class VideoTheoryLesson(
    val id: String,
    val title: String,
    val category: String,
    val durationLabel: String,
    val streamUrl: String,
    val summary: String,
    val transcript: String,
    val chapters: List<VideoChapter>,
    val captions: List<VideoCaption>,
    val offlineQuiz: List<OfflineQuizItem>
)

object AurionCurriculum {

    val tutorSubjects: List<TutorSubject> = listOf(
        TutorSubject(
            id = "tutor_networking",
            title = "Networking",
            subtitle = "OSI layers, TCP 3-way handshake, packets & routing",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Packet Encapsulation & OSI Layers",
                    explanation = "Data travels down 7 OSI layers from Application (HTTP/TLS) to Transport (TCP segments with ports), Network (IP packets), Data Link (MAC frames), and Physical signals.",
                    diagramNodes = listOf("App (TLS)", "Transport (TCP)", "Network (IP)", "Link (MAC)", "Wire / Wi-Fi"),
                    keyTakeaway = "Every security control operates at a specific layer: TLS at Layer 6/7, Firewalls at Layer 3/4/7."
                ),
                TutorLessonStep(
                    title = "2. TCP 3-Way Handshake",
                    explanation = "Before data flows reliably, Client sends SYN, Server replies SYN-ACK, and Client confirms ACK. SYN-flood defenses like SYN cookies protect the half-open queue.",
                    diagramNodes = listOf("Client", "SYN ->", "<- SYN-ACK", "ACK ->", "Established"),
                    keyTakeaway = "Stateful firewalls track handshake flags to drop unsolicited bogus packets."
                ),
                TutorLessonStep(
                    title = "3. Zero-Trust Network Segmentation",
                    explanation = "Modern Indian banking and cloud architectures isolate databases inside private subnets, allowing only TLS-authenticated API traffic from DMZ gateways.",
                    diagramNodes = listOf("Internet", "WAF / Gateway", "App Subnet", "Firewall ACL", "Private DB"),
                    keyTakeaway = "Never expose database ports (3306, 5432, 27017) directly to the public internet."
                )
            ),
            checkQuestion = "Why does a stateful firewall track TCP flags like SYN and ACK?",
            expectedConcept = "To verify connections follow a valid handshake state and drop unsolicited or spoofed packets."
        ),
        TutorSubject(
            id = "tutor_linux",
            title = "Linux",
            subtitle = "Permissions, processes, systemd & server hardening",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Least Privilege & File Permissions",
                    explanation = "Linux separates Owner (u), Group (g), and Others (o) with Read (4), Write (2), and Execute (1). Mode 600 keeps SSH private keys readable only by the owner.",
                    diagramNodes = listOf("Owner (rwx=7)", "Group (r-x=5)", "Others (---=0)", "chmod 750", "Least Privilege"),
                    keyTakeaway = "Never run chmod 777 on production files or scripts."
                ),
                TutorLessonStep(
                    title = "2. Process & Socket Auditing",
                    explanation = "Defenders inspect active processes with ps aux and listening sockets with ss -tulnp to spot unauthorized services bound to 0.0.0.0.",
                    diagramNodes = listOf("ps aux", "PID Tree", "ss -tulnp", "Open Ports", "Audit Logs"),
                    keyTakeaway = "Unrecognized listening ports are a primary indicator of compromise."
                )
            ),
            checkQuestion = "What permission should an SSH private key file (~/.ssh/id_ed25519) have and why?",
            expectedConcept = "600 (rw-------) so only the file owner can read/write it and other local users cannot steal the private key."
        ),
        TutorSubject(
            id = "tutor_ethical",
            title = "Ethical Cybersecurity",
            subtitle = "Authorization, scope, responsible disclosure & CERT-In",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Explicit Written Authorization",
                    explanation = "Ethical security testing strictly requires prior written authorization and a clearly defined scope. Testing systems without permission violates India's IT Act Section 43/66.",
                    diagramNodes = listOf("Written Scope", "Rules of Engagement", "Safe Testing", "Evidence Log", "Remediation"),
                    keyTakeaway = "Authorization separates ethical security engineering from illegal intrusion."
                ),
                TutorLessonStep(
                    title = "2. Coordinated Vulnerability Disclosure",
                    explanation = "When a flaw is found under a bug bounty or VDP, report reproducible steps privately to the vendor or CERT-In so defenders can patch before exploitation.",
                    diagramNodes = listOf("Discover Flaw", "Verify Safely", "Private Report", "Vendor Patch", "Public Advisory"),
                    keyTakeaway = "Never exfiltrate real user data to prove a vulnerability."
                )
            ),
            checkQuestion = "What is the very first requirement before performing any security assessment on a system?",
            expectedConcept = "Obtaining explicit written authorization and defined Rules of Engagement from the system owner."
        ),
        TutorSubject(
            id = "tutor_web",
            title = "Web Security",
            subtitle = "OWASP Top 10, CSRF, XSS, SQLi & HTTPS headers",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Injection & Parameterized Queries",
                    explanation = "SQL injection happens when untrusted input is concatenated into SQL strings. Parameterized queries bind input strictly as data, never executable SQL.",
                    diagramNodes = listOf("User Input", "PreparedStatement", "Bound Parameter", "DB Engine", "Safe Query"),
                    keyTakeaway = "Always separate code from untrusted user data."
                ),
                TutorLessonStep(
                    title = "2. XSS Defense & Content-Security-Policy",
                    explanation = "Output encoding neutralizes <script> tags, while a strict Content-Security-Policy (CSP) blocks unauthorized inline scripts and external script origins.",
                    diagramNodes = listOf("Untrusted Text", "HTML Encoding", "CSP Header", "HttpOnly Cookie", "Browser"),
                    keyTakeaway = "Combine contextual output encoding with HttpOnly cookies and CSP."
                )
            ),
            checkQuestion = "How do parameterized queries prevent SQL injection?",
            expectedConcept = "They treat user input strictly as bound literal data values rather than executable SQL syntax."
        ),
        TutorSubject(
            id = "tutor_crypto",
            title = "Cryptography",
            subtitle = "AES-GCM, SHA-256, RSA/ECC, salting & TLS 1.3",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Hashing vs Encryption",
                    explanation = "Hashing (SHA-256) is one-way for integrity verification. Encryption (AES-256-GCM) is two-way with a secret key and authentication tag.",
                    diagramNodes = listOf("Plaintext", "AES-256-GCM + IV", "Ciphertext + Tag", "Key Exchange", "Integrity"),
                    keyTakeaway = "Passwords must use slow salted KDFs like Argon2id or bcrypt, never raw SHA-256."
                ),
                TutorLessonStep(
                    title = "2. Asymmetric Keys & Digital Signatures",
                    explanation = "Public keys encrypt or verify signatures; private keys decrypt or sign. TLS 1.3 uses ECDHE for forward secrecy so past traffic stays safe even if a server key leaks.",
                    diagramNodes = listOf("Private Key Sign", "Public Key Verify", "ECDHE", "Forward Secrecy", "TLS 1.3"),
                    keyTakeaway = "Never reuse nonces/IVs in AES-GCM."
                )
            ),
            checkQuestion = "Why should passwords be stored with Argon2id or bcrypt instead of plain SHA-256?",
            expectedConcept = "Slow, salted password hashing resists GPU brute-force and rainbow-table attacks, unlike fast hashes like SHA-256."
        ),
        TutorSubject(
            id = "tutor_forensics",
            title = "Digital Forensics",
            subtitle = "Chain of custody, SHA-256 imaging & timeline analysis",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Preservation & Chain of Custody",
                    explanation = "Forensic investigators work on bit-for-bit read-only copies and compute SHA-256 hashes before and after analysis to prove evidence was never altered.",
                    diagramNodes = listOf("Original Media", "Write Blocker", "Forensic Image", "SHA-256 Hash", "Custody Log"),
                    keyTakeaway = "Never analyze or modify the original suspect disk directly."
                ),
                TutorLessonStep(
                    title = "2. Artifact & Log Correlation",
                    explanation = "Correlating auth logs, file MACB timestamps, and magic bytes uncovers hidden payloads and exact attacker dwell time.",
                    diagramNodes = listOf("Auth Logs", "File Timestamps", "Magic Bytes", "UTC Normalize", "Timeline"),
                    keyTakeaway = "Always normalize all forensic logs to UTC."
                )
            ),
            checkQuestion = "Why do forensic analysts verify SHA-256 hashes of disk images?",
            expectedConcept = "To cryptographically prove evidence integrity and confirm the copy matches the original bit-for-bit."
        ),
        TutorSubject(
            id = "tutor_coding",
            title = "Secure Coding",
            subtitle = "Input validation, secret management & memory safety",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Never Hardcode Secrets",
                    explanation = "API keys, signing passwords, and DB credentials must live in environment secret managers or Android Keystore—never inside source code or Git history.",
                    diagramNodes = listOf("Source Code", "Git Pre-Commit", "Secrets Vault", "Android Keystore", "Runtime"),
                    keyTakeaway = "Once pushed to Git, a secret must be considered compromised and rotated."
                ),
                TutorLessonStep(
                    title = "2. Allowlist Input Validation",
                    explanation = "Validate types, lengths, and strict regex allowlists on the server side—never trust client-side UI checks alone.",
                    diagramNodes = listOf("Client Input", "Schema Check", "Allowlist Regex", "Bounds Check", "Safe Handler"),
                    keyTakeaway = "Allowlists reject unknown payloads by default; blocklists miss bypasses."
                )
            ),
            checkQuestion = "Why is allowlist validation safer than blocklist validation?",
            expectedConcept = "Allowlists accept only known-good formats and reject everything else by default, whereas attackers bypass blocklists with encoding tricks."
        ),
        TutorSubject(
            id = "tutor_ir",
            title = "Incident Response",
            subtitle = "NIST PICERL lifecycle, containment & recovery",
            steps = listOf(
                TutorLessonStep(
                    title = "1. Prepare & Identify",
                    explanation = "SOC teams prepare playbooks, backups, and SIEM alerts beforehand so anomalous logins or data spikes are detected in minutes.",
                    diagramNodes = listOf("Preparation", "SIEM Alert", "Triage", "Scope Check", "Confirmed Incident"),
                    keyTakeaway = "Preparation before an incident determines recovery speed."
                ),
                TutorLessonStep(
                    title = "2. Contain, Eradicate & Recover",
                    explanation = "Isolate compromised hosts from the network without wiping volatile memory, revoke exposed tokens, patch root causes, and restore from verified clean backups.",
                    diagramNodes = listOf("Isolate Host", "Revoke Tokens", "Patch Flaw", "Clean Restore", "Lessons Learned"),
                    keyTakeaway = "Always isolate before wiping so forensic root cause is preserved."
                )
            ),
            checkQuestion = "Why should a compromised server be network-isolated before wiping or rebooting?",
            expectedConcept = "To stop lateral movement while preserving volatile memory and forensic evidence to identify the root cause."
        )
    )

    private const val SAMPLE_VIDEO_A = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val SAMPLE_VIDEO_B = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"
    private const val SAMPLE_VIDEO_C = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"

    val videoLessons: List<VideoTheoryLesson> = listOf(
        VideoTheoryLesson(
            id = "vid_fundamentals",
            title = "Computer Fundamentals & Security Architecture",
            category = "Foundations",
            durationLabel = "08:40",
            streamUrl = SAMPLE_VIDEO_A,
            summary = "Understand CPU privilege rings, OS kernel vs user space, memory isolation, and how hardware security modules protect keys.",
            transcript = "Every modern computer enforces separation between Kernel Mode (Ring 0) and User Mode (Ring 3). Applications run in isolated virtual address spaces so one crashed or compromised app cannot read another app's secrets. Secure Boot verifies cryptographic signatures of the bootloader and OS kernel before execution.",
            chapters = listOf(
                VideoChapter("CPU Rings & Kernel Isolation", 0L, "00:00"),
                VideoChapter("Virtual Memory & ASLR", 45_000L, "00:45"),
                VideoChapter("Secure Boot & Hardware Keystore", 90_000L, "01:30")
            ),
            captions = listOf(
                VideoCaption(0L, 12_000L, "Welcome to AURION. Kernel Mode (Ring 0) manages hardware; User Mode runs apps safely."),
                VideoCaption(12_000L, 25_000L, "ASLR randomizes memory layouts so attackers cannot predict function addresses."),
                VideoCaption(25_000L, 60_000L, "Secure Boot verifies cryptographic signatures before loading the OS.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Why do operating systems separate Kernel Mode from User Mode?",
                    listOf("To isolate user apps from direct hardware and other apps' memory", "To make Wi-Fi faster", "To disable passwords", "To skip encryption"),
                    0,
                    "Privilege separation prevents user-space bugs from compromising the entire OS kernel."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_networking",
            title = "Networking Fundamentals for Defenders",
            category = "Networking",
            durationLabel = "10:15",
            streamUrl = SAMPLE_VIDEO_B,
            summary = "Master the OSI 7-layer model, switches vs routers, NAT, and how traffic is inspected at network boundaries.",
            transcript = "Networking connects devices through layered encapsulation. Switches forward Ethernet frames using MAC addresses within a LAN, while routers forward IP packets across subnets. Understanding each layer helps defenders place firewalls, IDS sensors, and TLS termination properly.",
            chapters = listOf(
                VideoChapter("OSI 7-Layer Breakdown", 0L, "00:00"),
                VideoChapter("Switching vs Routing", 40_000L, "00:40"),
                VideoChapter("Network Defense Boundaries", 80_000L, "01:20")
            ),
            captions = listOf(
                VideoCaption(0L, 15_000L, "The OSI model splits network communication into 7 clean responsibilities."),
                VideoCaption(15_000L, 45_000L, "Routers operate at Layer 3 using IP addresses and routing tables.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which OSI layer handles IP addressing and packet routing?",
                    listOf("Layer 2 Data Link", "Layer 3 Network", "Layer 5 Session", "Layer 7 Application"),
                    1,
                    "Layer 3 (Network) handles logical IP addressing and routing across networks."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_ip_addresses",
            title = "IP Addresses, Subnets & CIDR Notation",
            category = "Networking",
            durationLabel = "07:50",
            streamUrl = SAMPLE_VIDEO_C,
            summary = "Decode IPv4 vs IPv6, RFC 1918 private ranges, CIDR masks like /24, and subnet isolation.",
            transcript = "IPv4 uses 32-bit addresses while IPv6 uses 128-bit addresses. Private ranges (10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16) stay inside internal networks via NAT. CIDR notation like 192.168.10.0/24 locks the first 24 bits for the network and leaves 8 bits for hosts.",
            chapters = listOf(
                VideoChapter("IPv4 & IPv6 Structure", 0L, "00:00"),
                VideoChapter("Private RFC 1918 Ranges", 35_000L, "00:35"),
                VideoChapter("CIDR Subnetting in Firewalls", 75_000L, "01:15")
            ),
            captions = listOf(
                VideoCaption(0L, 20_000L, "A /24 CIDR subnet defines 256 total addresses, with 254 usable host IPs."),
                VideoCaption(20_000L, 50_000L, "RFC 1918 private IP ranges cannot be routed directly across the public internet.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which IPv4 address belongs to a private RFC 1918 network?",
                    listOf("8.8.8.8", "10.24.5.12", "1.1.1.1", "172.64.10.1"),
                    1,
                    "10.0.0.0/8 is reserved exclusively for private internal networks."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_dns",
            title = "DNS Architecture, Records & DNSSEC",
            category = "Networking",
            durationLabel = "09:10",
            streamUrl = SAMPLE_VIDEO_A,
            summary = "How recursive resolvers query Root, TLD, and Authoritative servers—and how SPF, DKIM, DMARC, and DNSSEC stop spoofing.",
            transcript = "DNS translates human-readable domains into IP addresses. A records map IPv4, AAAA maps IPv6, MX handles mail routing, and TXT stores SPF/DKIM anti-phishing policies. DNSSEC signs records cryptographically so resolvers reject forged responses.",
            chapters = listOf(
                VideoChapter("Recursive Resolution Flow", 0L, "00:00"),
                VideoChapter("A, AAAA, MX & TXT Records", 30_000L, "00:30"),
                VideoChapter("DNSSEC & Anti-Spoofing", 65_000L, "01:05")
            ),
            captions = listOf(
                VideoCaption(0L, 20_000L, "DNS resolvers walk Root -> TLD -> Authoritative nameservers."),
                VideoCaption(20_000L, 50_000L, "DNSSEC protects clients against DNS cache poisoning using digital signatures.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which DNS record maps a domain name to an IPv6 address?",
                    listOf("A", "AAAA", "MX", "PTR"),
                    1,
                    "AAAA records store 128-bit IPv6 addresses, while A records store 32-bit IPv4 addresses."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_ports",
            title = "Ports, Protocols & Service Hardening",
            category = "Networking",
            durationLabel = "08:20",
            streamUrl = SAMPLE_VIDEO_B,
            summary = "Identify well-known ports (22 SSH, 53 DNS, 443 HTTPS) and replace insecure plaintext protocols.",
            transcript = "Ports 0-1023 are well-known service ports. HTTPS uses TCP 443 with TLS encryption, whereas legacy HTTP uses plaintext TCP 80. SSH on TCP 22 replaces insecure Telnet (23) with strong encrypted authentication.",
            chapters = listOf(
                VideoChapter("TCP vs UDP Transport", 0L, "00:00"),
                VideoChapter("Critical Service Ports", 35_000L, "00:35"),
                VideoChapter("Retiring Plaintext Protocols", 70_000L, "01:10")
            ),
            captions = listOf(
                VideoCaption(0L, 20_000L, "Always prefer encrypted protocols like HTTPS (443) and SSH (22)."),
                VideoCaption(20_000L, 50_000L, "Close unused listening ports to shrink your attack surface.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which encrypted protocol and port should replace Telnet (port 23)?",
                    listOf("FTP on port 21", "SSH on port 22", "HTTP on port 80", "SMTP on port 25"),
                    1,
                    "SSH (port 22) encrypts remote terminal sessions end-to-end."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_linux",
            title = "Linux Administration & Security Hardening",
            category = "Systems",
            durationLabel = "11:30",
            streamUrl = SAMPLE_VIDEO_C,
            summary = "Master bash navigation, file permissions, sudoers, firewalld/ufw, and auth.log auditing.",
            transcript = "Linux powers cloud servers worldwide. Administrators inspect /var/log/auth.log for failed SSH attempts, enforce SSH key-only login, enable ufw default-deny incoming rules, and apply automatic security patches.",
            chapters = listOf(
                VideoChapter("Filesystem & Permissions", 0L, "00:00"),
                VideoChapter("SSH & Sudo Hardening", 40_000L, "00:40"),
                VideoChapter("System Logs & Monitoring", 85_000L, "01:25")
            ),
            captions = listOf(
                VideoCaption(0L, 20_000L, "Use principle of least privilege with chmod and sudo."),
                VideoCaption(20_000L, 50_000L, "Disable root SSH password logins and require SSH keys.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which numeric chmod gives the owner rwx and group/others no permissions?",
                    listOf("777", "700", "644", "555"),
                    1,
                    "700 sets rwx (7) for owner and --- (0) for group and others."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_ethical",
            title = "Ethical Cybersecurity & Legal Frameworks",
            category = "Governance",
            durationLabel = "09:00",
            streamUrl = SAMPLE_VIDEO_A,
            summary = "Rules of engagement, India IT Act compliance, CERT-In reporting, and defensive mindset.",
            transcript = "Ethical cybersecurity professionals defend organizations lawfully. Every test starts with written permission, strict scope boundaries, safe proof-of-concept limits, and actionable remediation guidance.",
            chapters = listOf(
                VideoChapter("Scope & Written Consent", 0L, "00:00"),
                VideoChapter("IT Act & CERT-In Guidelines", 35_000L, "00:35"),
                VideoChapter("Responsible Reporting", 70_000L, "01:10")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Never test any external server or app without explicit written permission.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "What should an ethical researcher do after discovering a vulnerability under a bug bounty program?",
                    listOf("Post exploits publicly immediately", "Submit a private reproducible report to the security team", "Sell it online", "Download user tables"),
                    1,
                    "Coordinated disclosure protects users while giving defenders time to patch."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_web_sec",
            title = "Web Security & OWASP Top 10 Defenses",
            category = "AppSec",
            durationLabel = "12:15",
            streamUrl = SAMPLE_VIDEO_B,
            summary = "Defeat Broken Access Control, SQL Injection, XSS, and CSRF with modern framework controls.",
            transcript = "Broken Access Control happens when servers forget to verify ownership on every API call. SQL Injection is eliminated by prepared statements, XSS by contextual escaping plus CSP, and CSRF by SameSite cookies and anti-CSRF tokens.",
            chapters = listOf(
                VideoChapter("Access Control Checks", 0L, "00:00"),
                VideoChapter("SQLi & XSS Defenses", 45_000L, "00:45"),
                VideoChapter("CSRF & Session Security", 90_000L, "01:30")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Always enforce authorization checks server-side on every request.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which cookie attribute prevents JavaScript document.cookie from reading session tokens?",
                    listOf("Domain", "HttpOnly", "Max-Age", "Path"),
                    1,
                    "HttpOnly blocks client-side scripts from accessing sensitive cookies during an XSS attempt."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_crypto",
            title = "Applied Cryptography & TLS 1.3",
            category = "Cryptography",
            durationLabel = "10:45",
            streamUrl = SAMPLE_VIDEO_C,
            summary = "Symmetric AEAD encryption, hashing, PKI certificates, and perfect forward secrecy.",
            transcript = "TLS 1.3 protects web and mobile traffic with authenticated encryption (AES-GCM or ChaCha20-Poly1305) and ephemeral Diffie-Hellman key exchange. Certificate Authorities sign X.509 certificates so clients verify server identity.",
            chapters = listOf(
                VideoChapter("AEAD Ciphers (AES-GCM)", 0L, "00:00"),
                VideoChapter("X.509 PKI & Trust Chains", 40_000L, "00:40"),
                VideoChapter("TLS 1.3 Handshake", 80_000L, "01:20")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "AEAD ciphers like AES-GCM guarantee both confidentiality and tamper detection.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "What does AEAD encryption (like AES-GCM) provide beyond secrecy?",
                    listOf("Integrity & authenticity tag verification", "Faster DNS lookup", "Passwordless SSH", "Smaller PNG files"),
                    0,
                    "Authenticated Encryption with Associated Data detects any tampering with ciphertext."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_forensics",
            title = "Digital Forensics & Evidence Integrity",
            category = "DFIR",
            durationLabel = "09:40",
            streamUrl = SAMPLE_VIDEO_A,
            summary = "Forensic acquisition, file signatures (magic bytes), metadata, and timeline reconstruction.",
            transcript = "Digital forensics preserves volatile memory and disk evidence using hardware write blockers and SHA-256 verification. Analysts check magic bytes (e.g. %PDF or PNG headers) to detect disguised files.",
            chapters = listOf(
                VideoChapter("Order of Volatility", 0L, "00:00"),
                VideoChapter("Magic Bytes & File Carving", 35_000L, "00:35"),
                VideoChapter("Chain of Custody", 70_000L, "01:10")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Collect most volatile evidence first: CPU/RAM before disk backups.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "According to the Order of Volatility, which should be captured before disk storage?",
                    listOf("RAM / running process memory", "Printed paper logs", "Archived cold tapes", "Old backups"),
                    0,
                    "RAM contents disappear immediately on power loss, so volatile memory comes first."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_secure_coding",
            title = "Secure Coding & SDLC Practices",
            category = "AppSec",
            durationLabel = "09:20",
            streamUrl = SAMPLE_VIDEO_B,
            summary = "Shift-left security: SAST, dependency scanning, safe deserialization, and secret hygiene.",
            transcript = "Secure coding embeds defense into every commit: validate inputs against strict schemas, keep dependencies patched, avoid unsafe deserialization, and enforce code review plus automated CI security checks.",
            chapters = listOf(
                VideoChapter("Input & Schema Validation", 0L, "00:00"),
                VideoChapter("Supply Chain & Dependency Audit", 40_000L, "00:40"),
                VideoChapter("CI/CD Secret Scanning", 75_000L, "01:15")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Never deserialize untrusted binary blobs without strict type allowlists.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "What is the safest way to manage API credentials in an Android project?",
                    listOf("Hardcode in MainActivity.kt", "Commit to README.md", "Keep secrets out of APK/Git via backend proxy or App Check", "Email them in plain text"),
                    2,
                    "Client APKs can be decompiled; sensitive keys belong on a protected backend or attested via App Check."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_firewalls",
            title = "Firewalls, WAF & Zero-Trust Filtering",
            category = "Defense",
            durationLabel = "08:55",
            streamUrl = SAMPLE_VIDEO_C,
            summary = "Stateless ACLs vs stateful inspection, default-deny policies, egress filtering, and WAF rules.",
            transcript = "A strong firewall policy follows default-deny: drop all inbound traffic unless explicitly allowed for a documented service port. Egress filtering prevents compromised hosts from calling unauthorized external C2 servers.",
            chapters = listOf(
                VideoChapter("Default-Deny Rule Ordering", 0L, "00:00"),
                VideoChapter("Stateful vs Application WAF", 35_000L, "00:35"),
                VideoChapter("Egress Filtering", 70_000L, "01:10")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Firewall rules evaluate top-to-bottom; place specific allows before catch-all DENY.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "Which firewall design posture minimizes exposure of unknown services?",
                    listOf("Allow all, block a few ports", "Default-deny with explicit minimal allow rules", "Disable logging", "Open port 22 to 0.0.0.0/0"),
                    1,
                    "Default-deny ensures only explicitly approved traffic enters or exits."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_ir",
            title = "Incident Response & SOC Playbooks",
            category = "DFIR",
            durationLabel = "10:05",
            streamUrl = SAMPLE_VIDEO_A,
            summary = "Walk through NIST PICERL from SIEM alert triage to containment, eradication, and post-incident review.",
            transcript = "Effective Incident Response minimizes blast radius. Teams triage indicators, contain affected endpoints, rotate compromised credentials, patch the entry vector, and conduct blameless post-mortems.",
            chapters = listOf(
                VideoChapter("SIEM Alert Triage", 0L, "00:00"),
                VideoChapter("Containment Strategies", 35_000L, "00:35"),
                VideoChapter("Recovery & Lessons Learned", 75_000L, "01:15")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Containment stops active damage while preserving evidence for root-cause analysis.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "What is the immediate goal of the Containment phase in Incident Response?",
                    listOf("Delete all logs", "Limit spread and stop ongoing damage without destroying evidence", "Publish a press release first", "Format every laptop"),
                    1,
                    "Containment isolates impacted systems quickly while keeping forensic clues intact."
                )
            )
        ),
        VideoTheoryLesson(
            id = "vid_api_security",
            title = "API Security: JWT, OAuth2 & BOLA Defense",
            category = "AppSec",
            durationLabel = "11:00",
            streamUrl = SAMPLE_VIDEO_B,
            summary = "Prevent Broken Object Level Authorization (BOLA/IDOR), validate JWT signatures, and enforce rate limits.",
            transcript = "APIs power mobile apps and UPI/fintech systems. Never trust client-supplied userIds in URLs—always compare the authenticated token UID against resource ownership. Validate JWT algorithms, enforce rate limiting, and minimize returned PII fields.",
            chapters = listOf(
                VideoChapter("BOLA / IDOR Prevention", 0L, "00:00"),
                VideoChapter("JWT Signature & Claims", 40_000L, "00:40"),
                VideoChapter("Rate Limiting & Zero Trust", 80_000L, "01:20")
            ),
            captions = listOf(
                VideoCaption(0L, 25_000L, "Always verify resource ownership on the server using the authenticated user token.")
            ),
            offlineQuiz = listOf(
                OfflineQuizItem(
                    "How do you prevent Broken Object Level Authorization (BOLA / IDOR) on an API endpoint like GET /orders/{id}?",
                    listOf("Hide the URL in the UI", "Verify server-side that order.ownerId == authenticatedUser.uid", "Use sequential numeric IDs", "Disable HTTPS"),
                    1,
                    "Server-side ownership verification ensures a user cannot access another user's record by changing the ID."
                )
            )
        )
    )
}
