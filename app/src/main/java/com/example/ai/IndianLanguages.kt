package com.example.ai

import java.util.Locale

data class AurionLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val bcp47Tag: String,
    val commonlySupportedTts: Boolean
)

object IndianLanguages {
    // English + all 22 Scheduled Languages of India (Eighth Schedule)
    val all: List<AurionLanguage> = listOf(
        AurionLanguage("en", "English", "English", "en-IN", true),
        AurionLanguage("hi", "Hindi", "हिन्दी", "hi-IN", true),
        AurionLanguage("as", "Assamese", "অসমীয়া", "as-IN", false),
        AurionLanguage("bn", "Bengali", "বাংলা", "bn-IN", true),
        AurionLanguage("brx", "Bodo", "बड़ो", "brx-IN", false),
        AurionLanguage("doi", "Dogri", "डोगरी", "doi-IN", false),
        AurionLanguage("gu", "Gujarati", "ગુજરાતી", "gu-IN", true),
        AurionLanguage("kn", "Kannada", "ಕನ್ನಡ", "kn-IN", true),
        AurionLanguage("ks", "Kashmiri", "कॉशुर / کٲشُر", "ks-IN", false),
        AurionLanguage("kok", "Konkani", "कोंकणी", "kok-IN", false),
        AurionLanguage("mai", "Maithili", "मैथिली", "mai-IN", false),
        AurionLanguage("ml", "Malayalam", "മലയാളം", "ml-IN", true),
        AurionLanguage("mni", "Manipuri", "ꯃꯩꯇꯩꯂꯣꯟ", "mni-IN", false),
        AurionLanguage("mr", "Marathi", "मराठी", "mr-IN", true),
        AurionLanguage("ne", "Nepali", "नेपाली", "ne-NP", true),
        AurionLanguage("or", "Odia", "ଓଡ଼ିଆ", "or-IN", false),
        AurionLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ", "pa-IN", true),
        AurionLanguage("sa", "Sanskrit", "संस्कृतम्", "sa-IN", false),
        AurionLanguage("sat", "Santali", "ᱥᱟᱱᱛᱟᱲᱤ", "sat-IN", false),
        AurionLanguage("sd", "Sindhi", "सिन्धी / سنڌي", "sd-IN", false),
        AurionLanguage("ta", "Tamil", "தமிழ்", "ta-IN", true),
        AurionLanguage("te", "Telugu", "తెలుగు", "te-IN", true),
        AurionLanguage("ur", "Urdu", "اردو", "ur-IN", true)
    )

    fun byCode(code: String): AurionLanguage =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all.first()

    fun toLocale(lang: AurionLanguage): Locale = Locale.forLanguageTag(lang.bcp47Tag)

    /**
     * Lightweight script + mixed-language heuristic detection for user prompts.
     */
    fun detectLanguageCode(text: String, fallbackCode: String = "en"): String {
        val sample = text.trim()
        if (sample.isEmpty()) return fallbackCode

        for (ch in sample) {
            val code = ch.code
            when (code) {
                in 0x0900..0x097F -> return if (fallbackCode in listOf("mr", "ne", "sa", "mai", "kok", "doi", "brx")) fallbackCode else "hi"
                in 0x0980..0x09FF -> return if (fallbackCode == "as") "as" else "bn"
                in 0x0A00..0x0A7F -> return "pa"
                in 0x0A80..0x0AFF -> return "gu"
                in 0x0B00..0x0B7F -> return "or"
                in 0x0B80..0x0BFF -> return "ta"
                in 0x0C00..0x0C7F -> return "te"
                in 0x0C80..0x0CFF -> return "kn"
                in 0x0D00..0x0D7F -> return "ml"
                in 0x0600..0x06FF -> return if (fallbackCode in listOf("ks", "sd")) fallbackCode else "ur"
                in 0x1C50..0x1C7F -> return "sat"
                in 0xABC0..0xABFF -> return "mni"
            }
        }

        val lower = sample.lowercase(Locale.ROOT)
        val hinglishTokens = listOf("kya", "kaise", "hai", "hain", "samjhao", "batao", "kyu", "kyun", "mera", "bhai", "sikhao")
        if (hinglishTokens.any { token -> Regex("\\b$token\\b").containsMatchIn(lower) }) {
            return "hi"
        }
        return fallbackCode
    }
}
