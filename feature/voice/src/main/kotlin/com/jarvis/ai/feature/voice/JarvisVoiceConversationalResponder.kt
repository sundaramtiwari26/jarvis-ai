package com.jarvis.ai.feature.voice

import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.UserPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Phase 2 local conversational responder supporting English, Hindi, and Hinglish.
 * Handles greetings, wake-word acknowledgements, time/date, status, and permissions
 * cleanly while clearly indicating when Phase 3+ AI Brain or device actions are needed.
 */
object JarvisVoiceConversationalResponder {

    data class Reply(
        val text: String,
        val tag: String,
        val shouldSpeak: Boolean = true
    )

    fun greetingReply(language: AssistantLanguage): Reply = when (language) {
        AssistantLanguage.ENGLISH -> Reply(
            text = "Good day, sir. How can I help you?",
            tag = "VOICE READY"
        )
        AssistantLanguage.HINDI -> Reply(
            text = "नमस्ते, मैं जार्विस हूँ। बताइए, मैं आपकी क्या मदद कर सकता हूँ?",
            tag = "VOICE READY"
        )
        AssistantLanguage.HINGLISH -> Reply(
            text = "Yes sir, Jarvis online hai. Bataiye, kya help chahiye?",
            tag = "VOICE READY"
        )
    }

    fun respond(
        input: String,
        preferences: UserPreferences,
        hudStatus: AssistantStatus,
        permissions: List<PermissionState>,
        nowMillis: Long = System.currentTimeMillis()
    ): Reply {
        val wakeResult = WakeWordMatcher.match(input)
        val effectiveInput = if (wakeResult.detected) {
            if (wakeResult.trailingCommand.isEmpty()) {
                return greetingReply(preferences.preferredLanguage)
            }
            wakeResult.trailingCommand
        } else {
            input.trim()
        }

        val lower = effectiveInput.lowercase()
        val lang = preferences.preferredLanguage

        return when {
            lower in setOf("hi", "hello", "hey", "namaste", "good morning", "good evening", "good afternoon") -> {
                greetingReply(lang)
            }

            lower.contains("who are you") || lower.contains("kaun ho") || lower.contains("कौन हो") -> {
                when (lang) {
                    AssistantLanguage.HINDI -> Reply(
                        text = "मैं जार्विस एआई हूँ, आपका पर्सनल वॉइस असिस्टेंट। अभी फेज़ 2 में मेरी स्पीच रिकग्निशन और टेक्स्ट-टू-स्पीच प्रणाली सक्रिय है।",
                        tag = "PHASE 2"
                    )
                    AssistantLanguage.HINGLISH -> Reply(
                        text = "Main Jarvis AI hoon, aapka personal voice assistant. Phase 2 mein meri voice listening aur speaking system active hai.",
                        tag = "PHASE 2"
                    )
                    AssistantLanguage.ENGLISH -> Reply(
                        text = "I am JARVIS AI, your personal Android assistant. In Phase 2, my speech recognition and text-to-speech engine are active.",
                        tag = "PHASE 2"
                    )
                }
            }

            lower.contains("time") || lower.contains("samay") || lower.contains("baje") || lower.contains("समय") -> {
                val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(nowMillis))
                when (lang) {
                    AssistantLanguage.HINDI -> Reply("अभी समय $timeStr हो रहा है।", "TIME")
                    AssistantLanguage.HINGLISH -> Reply("Abhi time $timeStr hua hai, sir.", "TIME")
                    AssistantLanguage.ENGLISH -> Reply("The current time is $timeStr.", "TIME")
                }
            }

            lower.contains("date") || lower.contains("tarikh") || lower.contains("today") || lower.contains("तारीख") -> {
                val dateStr = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date(nowMillis))
                when (lang) {
                    AssistantLanguage.HINDI -> Reply("आज की तारीख $dateStr है।", "DATE")
                    AssistantLanguage.HINGLISH -> Reply("Aaj ki date $dateStr hai.", "DATE")
                    AssistantLanguage.ENGLISH -> Reply("Today is $dateStr.", "DATE")
                }
            }

            lower.contains("status") || lower.contains("diagnostic") -> {
                val granted = permissions.count { it.isGranted }
                when (lang) {
                    AssistantLanguage.HINDI -> Reply(
                        "सिस्टम स्थिति: भाषा ${lang.displayName}, स्पीच स्पीड ${"%.1f".format(preferences.speechSpeed)}x, और $granted/${permissions.size} अनुमतियाँ सक्रिय हैं।",
                        "DIAGNOSTIC"
                    )
                    AssistantLanguage.HINGLISH -> Reply(
                        "Status check complete: HUD ${hudStatus.label} hai, language ${lang.displayName}, speed ${"%.1f".format(preferences.speechSpeed)}x, aur $granted/${permissions.size} permissions granted hain.",
                        "DIAGNOSTIC"
                    )
                    AssistantLanguage.ENGLISH -> Reply(
                        "Phase 2 Diagnostics: HUD is ${hudStatus.label}, language is ${lang.displayName}, speech speed is ${"%.1f".format(preferences.speechSpeed)}x, and $granted of ${permissions.size} optional permissions are granted.",
                        "DIAGNOSTIC"
                    )
                }
            }

            lower.contains("permission") || lower.contains("anumati") -> {
                val summary = permissions.joinToString(", ") {
                    "${it.spec.title}: ${if (it.isGranted) "Granted" else "Not granted"}"
                }
                Reply(
                    text = "Permission summary: $summary.",
                    tag = "PERMISSIONS"
                )
            }

            lower.contains("help") || lower.contains("madad") || lower.contains("मदद") -> {
                when (lang) {
                    AssistantLanguage.HINDI -> Reply(
                        "आप मुझसे समय, तारीख, सिस्टम स्टेटस, या अनुमतियों के बारे में पूछ सकते हैं। एआई ब्रेन फेज़ 3 में और फोन कॉल व सर्च फेज़ 4 और 5 में जुड़ेंगे।",
                        "HELP"
                    )
                    AssistantLanguage.HINGLISH -> Reply(
                        "Abhi aap mujhse time, date, status, permissions, ya greeting bol sakte hain. Phase 3 mein AI Brain aur Phase 4-5 mein calling aur Google/YouTube actions add honge.",
                        "HELP"
                    )
                    AssistantLanguage.ENGLISH -> Reply(
                        "In Phase 2, you can speak or type commands like time, date, status, permissions, or 'Hey Jarvis'. Phase 3 connects the modular AI Brain, and Phases 4-7 add calling, search, apps, and reminders.",
                        "HELP"
                    )
                }
            }

            else -> {
                when (lang) {
                    AssistantLanguage.HINDI -> Reply(
                        "मैंने सुना: \"$effectiveInput\"। अभी फेज़ 2 लोकल वॉइस मोड सक्रिय है; सामान्य एआई प्रश्नों और ऑटोमेशन के लिए फेज़ 3 एआई ब्रेन जोड़ा जाएगा।",
                        "VOICE CAPTURED"
                    )
                    AssistantLanguage.HINGLISH -> Reply(
                        "Maine suna: \"$effectiveInput\". Abhi Phase 2 local voice loop active hai; smart AI answers aur phone actions Phase 3 se 7 mein connect honge.",
                        "VOICE CAPTURED"
                    )
                    AssistantLanguage.ENGLISH -> Reply(
                        "Heard: \"$effectiveInput\". Phase 2 voice capture and speech output are active; Phase 3 will connect the configurable AI Brain for general reasoning and multi-step actions.",
                        "VOICE CAPTURED"
                    )
                }
            }
        }
    }
}
