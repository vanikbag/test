package com.example.batteryinfo.ai

import com.example.batteryinfo.R

/**
 * Пошаговые инструкции по получению API-ключа для каждого провайдера.
 * Тексты шагов хранятся в строковых ресурсах.
 */
object ApiKeyGuides {
    data class Guide(
        val providerId: String,
        val url: String,
        val stepsRes: Int,
        val tipRes: Int
    )

    val all: List<Guide> = listOf(
        Guide(
            providerId = "openai",
            url = "https://platform.openai.com/api-keys",
            stepsRes = R.array.guide_openai_steps,
            tipRes = R.string.guide_openai_tip
        ),
        Guide(
            providerId = "google",
            url = "https://aistudio.google.com/apikey",
            stepsRes = R.array.guide_google_steps,
            tipRes = R.string.guide_google_tip
        ),
        Guide(
            providerId = "groq",
            url = "https://console.groq.com/keys",
            stepsRes = R.array.guide_groq_steps,
            tipRes = R.string.guide_groq_tip
        ),
        Guide(
            providerId = "openrouter",
            url = "https://openrouter.ai/keys",
            stepsRes = R.array.guide_openrouter_steps,
            tipRes = R.string.guide_openrouter_tip
        ),
        Guide(
            providerId = "deepseek",
            url = "https://platform.deepseek.com/api_keys",
            stepsRes = R.array.guide_deepseek_steps,
            tipRes = R.string.guide_deepseek_tip
        ),
        Guide(
            providerId = "mistral",
            url = "https://console.mistral.ai/api-keys",
            stepsRes = R.array.guide_mistral_steps,
            tipRes = R.string.guide_mistral_tip
        )
    )

    fun byProvider(providerId: String): Guide =
        all.firstOrNull { it.providerId == providerId } ?: all.first()
}
