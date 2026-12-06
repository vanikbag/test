package com.example.batteryinfo.ai

/**
 * Пошаговые инструкции по получению API-ключа для каждого провайдера.
 */
object ApiKeyGuides {
    data class Guide(
        val providerId: String,
        val url: String,
        val steps: List<String>,
        val tip: String = ""
    )

    val all: List<Guide> = listOf(
        Guide(
            providerId = "openai",
            url = "https://platform.openai.com/api-keys",
            steps = listOf(
                "Откройте platform.openai.com и войдите в аккаунт (или зарегистрируйтесь).",
                "Перейдите в раздел «API keys».",
                "Нажмите «Create new secret key», задайте имя и создайте ключ.",
                "Скопируйте ключ (начинается с «sk-…») и вставьте его в поле «API ключ»."
            ),
            tip = "Ключ показывается один раз. Если потеряли — создайте новый."
        ),
        Guide(
            providerId = "google",
            url = "https://aistudio.google.com/apikey",
            steps = listOf(
                "Откройте aistudio.google.com/apikey и войдите в Google-аккаунт.",
                "Нажмите «Create API key».",
                "Выберите проект (или создайте новый) и скопируйте ключ.",
                "Вставьте ключ в поле «API ключ» и выберите провайдера «Google Gemini»."
            ),
            tip = "У Gemini есть бесплатный лимит запросов."
        ),
        Guide(
            providerId = "groq",
            url = "https://console.groq.com/keys",
            steps = listOf(
                "Зарегистрируйтесь на console.groq.com.",
                "Откройте раздел «API Keys».",
                "Нажмите «Create API Key» и скопируйте ключ (начинается с «gsk_…»).",
                "Вставьте ключ в поле «API ключ» и выберите провайдера «Groq»."
            ),
            tip = "Groq отвечает очень быстро и даёт бесплатный лимит."
        ),
        Guide(
            providerId = "openrouter",
            url = "https://openrouter.ai/keys",
            steps = listOf(
                "Войдите на openrouter.ai (можно через Google или GitHub).",
                "Откройте раздел «Keys».",
                "Нажмите «Create Key» и скопируйте ключ (начинается с «sk-or-…»).",
                "Вставьте ключ в поле «API ключ» и выберите провайдера «OpenRouter»."
            ),
            tip = "Через OpenRouter доступны модели разных компаний, но многие требуют пополненного баланса."
        ),
        Guide(
            providerId = "deepseek",
            url = "https://platform.deepseek.com/api_keys",
            steps = listOf(
                "Зарегистрируйтесь на platform.deepseek.com.",
                "Откройте раздел «API keys».",
                "Создайте новый ключ и скопируйте его (начинается с «sk-…»).",
                "Вставьте ключ в поле «API ключ» и выберите провайдера «DeepSeek»."
            ),
            tip = "Для работы модели нужен положительный баланс аккаунта."
        ),
        Guide(
            providerId = "mistral",
            url = "https://console.mistral.ai/api-keys",
            steps = listOf(
                "Войдите в console.mistral.ai.",
                "Откройте раздел «API Keys».",
                "Нажмите «Create new key» и скопируйте ключ.",
                "Вставьте ключ в поле «API ключ» и выберите провайдера «Mistral»."
            ),
            tip = "У Mistral есть пробный бесплатный лимит."
        )
    )

    fun byProvider(providerId: String): Guide =
        all.firstOrNull { it.providerId == providerId } ?: all.first()
}
