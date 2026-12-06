package com.example.batteryinfo.ai

object AiProviders {
    data class Provider(
        val id: String,
        val title: String,
        val baseUrl: String,
        val models: List<String>
    )

    val all: List<Provider> = listOf(
        Provider(
            id = "openai",
            title = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            models = listOf(
                "gpt-4o-mini",
                "gpt-4o",
                "gpt-4.1",
                "gpt-4.1-mini",
                "gpt-4.1-nano",
                "o4-mini"
            )
        ),
        Provider(
            id = "google",
            title = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            models = listOf(
                "gemini-2.0-flash",
                "gemini-2.0-flash-lite",
                "gemini-2.5-flash",
                "gemini-2.5-pro"
            )
        ),
        Provider(
            id = "groq",
            title = "Groq",
            baseUrl = "https://api.groq.com/openai/v1",
            models = listOf(
                "llama-3.3-70b-versatile",
                "llama-3.1-8b-instant",
                "openai/gpt-oss-120b",
                "openai/gpt-oss-20b",
                "qwen/qwen3-32b"
            )
        ),
        Provider(
            id = "openrouter",
            title = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            models = listOf(
                "openai/gpt-4o-mini",
                "anthropic/claude-3.5-sonnet",
                "google/gemini-2.0-flash-001",
                "deepseek/deepseek-chat",
                "meta-llama/llama-3.3-70b-instruct"
            )
        ),
        Provider(
            id = "deepseek",
            title = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            models = listOf("deepseek-chat", "deepseek-reasoner")
        ),
        Provider(
            id = "mistral",
            title = "Mistral",
            baseUrl = "https://api.mistral.ai/v1",
            models = listOf("mistral-small-latest", "mistral-large-latest", "open-mistral-nemo")
        )
    )

    fun byId(id: String): Provider = all.firstOrNull { it.id == id } ?: all.first()
}
