/* =========================================================
   BatteryInfo — landing page script
   i18n (ru/en/hy) · theme · timeline · effects
   ========================================================= */
(function () {
  "use strict";

  /* -------------------------------------------------------
     TRANSLATIONS
  ------------------------------------------------------- */
  const I18N = {
    ru: {
      /* header */
      nav_features: "Возможности", nav_screens: "Экраны", nav_tools: "Инструменты",
      nav_dev: "Разработка", nav_changelog: "История", nav_download: "Скачать",
      badge_version: "v0.0.1", badge_android: "Android 7.0+",
      badge_langs: "RU / EN / HY", badge_loc: "≈7 800 строк Kotlin",
      /* hero */
      hero_title: "Состояние аккумулятора в реальном времени",
      hero_sub: "BatteryInfo следит за батареей, предупреждает о перегреве и низком заряде, ведёт историю и отчёты, а ещё внутри — AI-помощник и 18 инструментов: от компаса и погоды до диктофона и генератора паролей.",
      cta_download: "Скачать APK", cta_github: "Открыть GitHub",
      stat_versions: "версии", stat_tools: "инструментов",
      stat_providers: "AI-провайдеров", stat_languages: "языка",
      /* mockup: main */
      m_main_categories: "Категории", m_cat_battery: "Батарея", m_cat_tools: "Инструменты",
      m_cat_network: "Сеть", m_cat_media: "Звук",
      k_status_charging: "Заряжается", m_eta: "До полного заряда: ≈ 48 мин",
      k_metric_temperature: "Температура", k_metric_voltage: "Напряжение",
      k_metric_health: "Состояние", k_metric_current: "Ток", k_health_good: "Хорошее",
      /* screens */
      screens_title: "Как это выглядит",
      screens_sub: "Шесть ключевых экранов приложения — от главного с батареей до AI-помощника.",
      k_details_title: "Подробности", k_metric_level: "Заряд",
      m_chart_sum: "Мин 41% · Макс 96% · Среднее 68% · 24 ч",
      k_metric_cycles: "Циклы зарядки",
      cap_details: "Подробности: график за 24 часа и метрики",
      k_chat_title: "Помощник",
      k_chat_greeting: "Привет! Я мини-помощник BatteryInfo. Могу рассказать о планах, последних изменениях и контактах разработчика.",
      m_chat_q: "Что нового в последней версии?",
      m_chat_a: "В 1.10.0: умный голосовой ввод, кнопка 🔊 для озвучки ответа и смена языка прямо в чате.",
      k_chip_whats_new: "Что нового?", k_chip_show_battery: "Показать заряд",
      k_chip_check_updates: "Проверить обновления",
      k_chat_input_hint: "Спросите про планы или изменения…",
      cap_chat: "AI-помощник: быстрые команды, голос, озвучка",
      k_tools_title: "Инструменты",
      k_tools_group_device: "Устройство и датчики", k_tool_device_info: "Об устройстве",
      k_tool_sensors: "Датчики", k_tool_compass: "Компас", k_tool_level: "Уровень",
      k_tools_group_utility: "Полезное", k_tool_password: "Генератор паролей",
      k_tool_notes: "Заметки", k_tool_calculator: "Калькулятор", k_tool_shopping: "Список покупок",
      k_tools_group_network: "Сеть", k_tool_network: "Сеть", k_tool_weather: "Погода",
      k_tool_recorder: "Диктофон", k_tool_stopwatch: "Секундомер",
      cap_tools: "18 инструментов в пяти категориях",
      k_weather_default_city: "Ереван", k_weather_clouds: "Облачно",
      m_humidity: "Влажность", m_wind: "Ветер", m_pressure: "Ощущается",
      k_weather_city_hint: "Город", k_weather_check: "Узнать погоду",
      cap_weather: "Погода без API-ключа и со списком мест Армении",
      k_settings_title: "Настройки", k_section_appearance: "Оформление",
      k_settings_theme: "Тема", theme_dark: "Тёмная",
      k_settings_schedule: "Расписание", k_section_language: "Язык",
      k_settings_language: "Язык", k_section_ai: "AI-помощник",
      k_settings_provider: "Провайдер", k_settings_model: "Модель",
      k_settings_api_key_hint: "API ключ",
      k_settings_key_note: "Ключ хранится только на этом устройстве.",
      cap_settings: "Настройки: оформление, язык, AI, уведомления",
      k_notif_hot_title: "Батарея перегревается",
      m_notif_hot: "Температура 43.2 °C. Отключите зарядку.",
      k_notif_low_title: "Низкий заряд",
      m_notif_low: "Осталось 15%. Подключите зарядное устройство.",
      k_notif_80_title: "Пора снять с зарядки",
      m_notif_80: "Заряд 80%. Для долговечности батареи лучше отключить зарядку.",
      m_widget_eta: "До 100%: 48 мин",
      cap_notif: "Уведомления, напоминания и виджет",
      /* features */
      feat_title: "Возможности",
      feat_sub: "Всё, что умеет BatteryInfo — от живых метрик батареи до AI-анализа и быстрых обновлений.",
      f1_t: "Батарея в реальном времени",
      f1_d: "Заряд, температура, напряжение, ток и циклы зарядки — живьём. Оценка времени до полного заряда прямо на главном экране.",
      f2_t: "История и отчёты",
      f2_d: "Графики за 24 часа, сводка мин/макс/среднее, экспорт истории в CSV и отчёт о батарее с анализом через AI.",
      f3_t: "Уведомления и напоминания",
      f3_d: "Предупреждения о низком заряде и перегреве, напоминания снять с зарядки на 80% и 100%, настраиваемые пороги.",
      f4_t: "Виджет и плитка",
      f4_d: "Виджет батареи на рабочий стол и плитка в шторке быстрых настроек — заряд и оставшееся время всегда под рукой.",
      f5_t: "AI-помощник",
      f5_d: "6 провайдеров (OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral), локальная база знаний, память диалога, голосовой ввод и озвучка ответов.",
      f6_t: "Быстрые обновления",
      f6_d: "Автопроверка релизов на GitHub, понятные сообщения об ошибках, скачивание и установка APK из приложения, окно «Что нового». Бета-обновления — только с вашего согласия, переключатель в настройках.",
      f7_t: "Диагностика и советы",
      f7_d: "Карточка диагностики при перегреве или аномальном состоянии, локальные советы по уходу и «Спросить AI» на любом параметре.",
      f8_t: "Приватность и локализация",
      f8_d: "API-ключ хранится только на устройстве в Android Keystore. Интерфейс полностью на русском, английском и армянском, тема по расписанию.",
      /* tools */
      tools_title: "Инструменты",
      tools_sub: "Пять категорий, 18 инструментов — без лишних разрешений и сторонних сервисов.",
      k_tool_hardware: "Тест железа", k_tool_steps: "Шагомер",
      m_ping: "Пинг", m_speed: "Скорость", m_ip: "IP и Wi-Fi",
      k_tools_group_media: "Звук и время", k_tool_breathing: "Дыхание",
      k_tools_group_data: "Данные", k_tool_export_csv: "Экспорт истории в CSV",
      k_tool_backup: "Резервная копия", k_tool_restore: "Восстановить из копии",
      ai_title: "AI-провайдеры",
      ai_note: "Свой ключ для каждого провайдера: проверка ключа, загрузка списка моделей, инструкции по получению ключа внутри приложения.",
      /* dev */
      dev_title: "Разработка",
      dev_sub: "Чистый Android на Kotlin, без единой сторонней библиотеки — весь интерфейс и графика написаны вручную.",
      dev_stack: "Стек и требования", dev_lang: "Язык", dev_sdk: "SDK",
      dev_jdk: "JDK", dev_gradle: "Gradle / AGP", dev_deps: "Зависимости",
      dev_none: "Нет — только Android SDK", dev_ui: "Интерфейс",
      dev_ui_v: "Activity + View на Canvas",
      dev_stats: "Статистика", dev_s_lines: "строк Kotlin", dev_s_files: "файлов .kt",
      dev_s_tools: "инструментов", dev_s_releases: "версии",
      dev_arch: "Архитектура",
      arch_data: "модели батареи, история, GitHub API, настройки, Keystore, общий конфиг",
      arch_ai: "ChatClient и провайдеры: OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral",
      arch_ui: "экраны, темы и языки, инструменты, виджет-графика",
      arch_update: "проверка релизов и установка APK",
      arch_alerts: "уведомления, плитка и виджет батареи",
      dev_struct: "Структура проекта",
      dev_build: "Сборка и релизы",
      dev_build_local: "Локально", dev_build_ci: "Автоматически (GitHub Actions)",
      ci_1: "Пушите тег <code>v1.11.0</code> в репозиторий.",
      ci_2: "Workflow собирает release APK и подписывает его.",
      ci_3: "Создаётся GitHub Release с файлом <code>BatteryInfo-&lt;версия&gt;.apk</code>.",
      ci_4: "Приложение само находит релиз и предлагает обновление.",
      dev_privacy: "Приватность: API-ключ хранится только на устройстве (Android Keystore) и уходит только выбранному AI-провайдеру. Аналитики и трекеров нет. Общие настройки синхронизируются через <code>app-config.json</code> в репозитории.",
      /* changelog */
      cl_title: "История версий",
      cl_sub: "Каждая версия — с заметными изменениями. Полный список доступен в приложении: Настройки → Что нового.",
      /* download */
      dl_title: "Установка",
      dl_sub: "BatteryInfo распространяется как APK через GitHub Releases. Приложение само проверяет обновления и устанавливает их.",
      dl_arch: "ARM64 / armv7", dl_size: "≈ 5 МБ", dl_free: "Бесплатно",
      dl_s1: "Откройте страницу релизов на GitHub и скачайте последний <code>BatteryInfo-&lt;версия&gt;.apk</code>.",
      dl_s2: "Разрешите установку из неизвестных источников для BatteryInfo в настройках Android.",
      dl_s3: "Установите APK и откройте приложение — данные батареи появятся сразу.",
      dl_s4: "Play Защита может предупредить об установке APK не из Play Маркета — это нормально.",
      /* plans */
      plans_ann_title: "Объявление",
      plans_ann: "Спасибо всем, кто пользуется нашими приложениями.",
      plans_road_title: "Планы",
      plans_road: "Пока альфа-версия. Идут разработки, в планах объединить всё в одно приложение.",
      plans_contact_title: "Связаться",
      /* footer */
      footer_note: "Сделано на Kotlin без зависимостей · Android 7.0+ · RU / EN / HY",
      footer_top: "Наверх ↑",
      /* timeline tags */
      tag_major: "Фича", tag_minor: "Фикс"
    },

    en: {
      nav_features: "Features", nav_screens: "Screens", nav_tools: "Tools",
      nav_dev: "Development", nav_changelog: "Changelog", nav_download: "Download",
      badge_version: "v0.0.1", badge_android: "Android 7.0+",
      badge_langs: "RU / EN / HY", badge_loc: "≈7,800 lines of Kotlin",
      hero_title: "Battery status in real time",
      hero_sub: "BatteryInfo watches your battery, warns about overheating and low charge, keeps history and reports — and inside there is an AI assistant and 18 tools: from compass and weather to a voice recorder and password generator.",
      cta_download: "Download APK", cta_github: "Open GitHub",
      stat_versions: "versions", stat_tools: "tools",
      stat_providers: "AI providers", stat_languages: "languages",
      m_main_categories: "Categories", m_cat_battery: "Battery", m_cat_tools: "Tools",
      m_cat_network: "Network", m_cat_media: "Sound",
      k_status_charging: "Charging", m_eta: "Until full: ≈ 48 min",
      k_metric_temperature: "Temperature", k_metric_voltage: "Voltage",
      k_metric_health: "Health", k_metric_current: "Current", k_health_good: "Good",
      screens_title: "How it looks",
      screens_sub: "Six key app screens — from the main battery screen to the AI assistant.",
      k_details_title: "Details", k_metric_level: "Charge",
      m_chart_sum: "Min 41% · Max 96% · Avg 68% · 24 h",
      k_metric_cycles: "Charge cycles",
      cap_details: "Details: 24-hour chart and metrics",
      k_chat_title: "Assistant",
      k_chat_greeting: "Hi! I am the BatteryInfo mini assistant. I can tell you about plans, recent changes and developer contacts.",
      m_chat_q: "What's new in the latest version?",
      m_chat_a: "In 1.10.0: smarter voice input, a 🔊 button to read replies aloud, and language switching right in the chat.",
      k_chip_whats_new: "What's new?", k_chip_show_battery: "Show battery",
      k_chip_check_updates: "Check for updates",
      k_chat_input_hint: "Ask about plans or changes…",
      cap_chat: "AI assistant: quick commands, voice, read-aloud",
      k_tools_title: "Tools",
      k_tools_group_device: "Device and sensors", k_tool_device_info: "About device",
      k_tool_sensors: "Sensors", k_tool_compass: "Compass", k_tool_level: "Level",
      k_tools_group_utility: "Utilities", k_tool_password: "Password generator",
      k_tool_notes: "Notes", k_tool_calculator: "Calculator", k_tool_shopping: "Shopping list",
      k_tools_group_network: "Network", k_tool_network: "Network", k_tool_weather: "Weather",
      k_tool_recorder: "Voice recorder", k_tool_stopwatch: "Stopwatch",
      cap_tools: "18 tools in five categories",
      k_weather_default_city: "Yerevan", k_weather_clouds: "Cloudy",
      m_humidity: "Humidity", m_wind: "Wind", m_pressure: "Feels like",
      k_weather_city_hint: "City", k_weather_check: "Get weather",
      cap_weather: "Weather without an API key and a list of Armenian places",
      k_settings_title: "Settings", k_section_appearance: "Appearance",
      k_settings_theme: "Theme", theme_dark: "Dark",
      k_settings_schedule: "Schedule", k_section_language: "Language",
      k_settings_language: "Language", k_section_ai: "AI assistant",
      k_settings_provider: "Provider", k_settings_model: "Model",
      k_settings_api_key_hint: "API key",
      k_settings_key_note: "The key is stored only on this device.",
      cap_settings: "Settings: appearance, language, AI, notifications",
      k_notif_hot_title: "Battery is overheating",
      m_notif_hot: "Temperature 43.2 °C. Unplug the charger.",
      k_notif_low_title: "Low battery",
      m_notif_low: "15% left. Connect the charger.",
      k_notif_80_title: "Time to unplug",
      m_notif_80: "80% charge. For battery longevity, it is better to disconnect the charger.",
      m_widget_eta: "Until 100%: 48 min",
      cap_notif: "Notifications, reminders and widget",
      feat_title: "Features",
      feat_sub: "Everything BatteryInfo can do — from live battery metrics to AI analysis and fast updates.",
      f1_t: "Battery in real time",
      f1_d: "Charge, temperature, voltage, current and charge cycles — live. Time-to-full estimate right on the home screen.",
      f2_t: "History and reports",
      f2_d: "24-hour charts, min/max/avg summary, CSV history export and a battery report with AI analysis.",
      f3_t: "Notifications and reminders",
      f3_d: "Low battery and overheating alerts, unplug reminders at 80% and 100%, configurable thresholds.",
      f4_t: "Widget and tile",
      f4_d: "Home screen battery widget and a quick settings tile — charge and remaining time always at hand.",
      f5_t: "AI assistant",
      f5_d: "6 providers (OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral), local knowledge base, chat memory, voice input and read-aloud replies.",
      f6_t: "Fast updates",
      f6_d: "Automatic GitHub release checks, clear error messages, APK download and install from the app, What's new dialog. Beta updates only with your consent — toggle in settings.",
      f7_t: "Diagnostics and tips",
      f7_d: "A diagnostics card on overheating or abnormal state, local battery care tips and Ask AI on any parameter.",
      f8_t: "Privacy and localization",
      f8_d: "The API key is stored only on the device in Android Keystore. Fully localized in Russian, English and Armenian, scheduled theme.",
      tools_title: "Tools",
      tools_sub: "Five categories, 18 tools — no extra permissions and no third-party services.",
      k_tool_hardware: "Hardware test", k_tool_steps: "Step counter",
      m_ping: "Ping", m_speed: "Speed test", m_ip: "IP and Wi-Fi",
      k_tools_group_media: "Sound and time", k_tool_breathing: "Breathing",
      k_tools_group_data: "Data", k_tool_export_csv: "Export history to CSV",
      k_tool_backup: "Backup", k_tool_restore: "Restore from backup",
      ai_title: "AI providers",
      ai_note: "Your own key for each provider: key check, model list loading, in-app instructions on how to get a key.",
      dev_title: "Development",
      dev_sub: "Pure Android on Kotlin with zero third-party libraries — all UI and graphics are written by hand.",
      dev_stack: "Stack and requirements", dev_lang: "Language", dev_sdk: "SDK",
      dev_jdk: "JDK", dev_gradle: "Gradle / AGP", dev_deps: "Dependencies",
      dev_none: "None — Android SDK only", dev_ui: "UI",
      dev_ui_v: "Activity + custom Views on Canvas",
      dev_stats: "Statistics", dev_s_lines: "lines of Kotlin", dev_s_files: ".kt files",
      dev_s_tools: "tools", dev_s_releases: "versions",
      dev_arch: "Architecture",
      arch_data: "battery models, history, GitHub API, settings, Keystore, shared config",
      arch_ai: "ChatClient and providers: OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral",
      arch_ui: "screens, themes and languages, tools, widget graphics",
      arch_update: "release checks and APK installation",
      arch_alerts: "notifications, tile and battery widget",
      dev_struct: "Project structure",
      dev_build: "Build and releases",
      dev_build_local: "Locally", dev_build_ci: "Automatically (GitHub Actions)",
      ci_1: "Push a tag like <code>v1.11.0</code> to the repository.",
      ci_2: "The workflow builds and signs the release APK.",
      ci_3: "A GitHub Release is created with <code>BatteryInfo-&lt;version&gt;.apk</code>.",
      ci_4: "The app finds the release itself and offers the update.",
      dev_privacy: "Privacy: the API key is stored only on the device (Android Keystore) and is sent only to the selected AI provider. No analytics or trackers. Shared settings sync via <code>app-config.json</code> in the repository.",
      cl_title: "Version history",
      cl_sub: "Every version comes with notable changes. The full list is available in the app: Settings → What's new.",
      dl_title: "Installation",
      dl_sub: "BatteryInfo is distributed as an APK via GitHub Releases. The app checks for updates and installs them itself.",
      dl_arch: "ARM64 / armv7", dl_size: "≈ 5 MB", dl_free: "Free",
      dl_s1: "Open the releases page on GitHub and download the latest <code>BatteryInfo-&lt;version&gt;.apk</code>.",
      dl_s2: "Allow installing from unknown sources for BatteryInfo in Android settings.",
      dl_s3: "Install the APK and open the app — battery data appears right away.",
      dl_s4: "Play Protect may warn about installing an APK outside the Play Store — this is normal.",
      plans_ann_title: "Announcement",
      plans_ann: "Thanks to everyone who uses our apps.",
      plans_road_title: "Plans",
      plans_road: "It's an alpha for now. Development is ongoing, with a plan to merge everything into one app.",
      plans_contact_title: "Contact",
      footer_note: "Made in Kotlin with no dependencies · Android 7.0+ · RU / EN / HY",
      footer_top: "Back to top ↑",
      tag_major: "Feature", tag_minor: "Fix"
    },

    hy: {
      nav_features: "Հնարավորություններ", nav_screens: "Էկրաններ", nav_tools: "Գործիքներ",
      nav_dev: "Մշակում", nav_changelog: "Փոփոխություններ", nav_download: "Ներբեռնել",
      badge_version: "v0.0.1", badge_android: "Android 7.0+",
      badge_langs: "RU / EN / HY", badge_loc: "≈7 800 տող Kotlin",
      hero_title: "Մարտկոցի վիճակը իրական ժամանակում",
      hero_sub: "BatteryInfo-ն հետևում է մարտկոցին, զգուշացնում գերտաքացման և ցածր լիցքի մասին, պահում պատմություն և հաշվետվություններ, իսկ ներսում կա AI օգնական և 18 գործիք՝ կողմնացույցից և եղանակից մինչև ձայնագրիչ և գաղտնաբառերի գեներատոր։",
      cta_download: "Ներբեռնել APK", cta_github: "Բացել GitHub-ը",
      stat_versions: "տարբերակ", stat_tools: "գործիք",
      stat_providers: "AI մատակարար", stat_languages: "լեզու",
      m_main_categories: "Կատեգորիաներ", m_cat_battery: "Մարտկոց", m_cat_tools: "Գործիքներ",
      m_cat_network: "Ցանց", m_cat_media: "Ձայն",
      k_status_charging: "Լիցքավորվում է", m_eta: "Մինչև լրիվ լիցք՝ ≈ 48 ր",
      k_metric_temperature: "Ջերմաստիճան", k_metric_voltage: "Լարում",
      k_metric_health: "Վիճակ", k_metric_current: "Հոսանք", k_health_good: "Լավ",
      screens_title: "Ինչպես է թվում",
      screens_sub: "Վեց հիմնական էկրան՝ մարտկոցի գլխավորից մինչև AI օգնական։",
      k_details_title: "Մանրամասներ", k_metric_level: "Լիցք",
      m_chart_sum: "Նվազ 41% · Առավ 96% · Միջին 68% · 24 ժ",
      k_metric_cycles: "Լիցքավորման ցիկլեր",
      cap_details: "Մանրամասներ՝ 24 ժամվա գրաֆիկ և ցուցանիշներ",
      k_chat_title: "Օգնական",
      k_chat_greeting: "Ողջույն։ Ես BatteryInfo-ի փոքր օգնականն եմ։ Կարող եմ պատմել պլանների, վերջին փոփոխությունների և մշակողի կապի մասին։",
      m_chat_q: "Ի՞նչ նոր է վերջին տարբերակում։",
      m_chat_a: "1.10.0-ում՝ խելացի ձայնային մուտք, 🔊 կոճակ պատասխանը բարձրաձայն կարդալու համար և լեզվի փոփոխում ուղղակի զրույցում։",
      k_chip_whats_new: "Ինչ նոր է?", k_chip_show_battery: "Ցույց տալ լիցքը",
      k_chip_check_updates: "Ստուգել թարմացումները",
      k_chat_input_hint: "Հարցրե՛ք պլանների կամ փոփոխությունների մասին…",
      cap_chat: "AI օգնական՝ արագ հրամաններ, ձայն, հնչեցում",
      k_tools_title: "Գործիքներ",
      k_tools_group_device: "Սարք և սենսորներ", k_tool_device_info: "Սարքի մասին",
      k_tool_sensors: "Սենսորներ", k_tool_compass: "Կողմնացույց", k_tool_level: "Մակարդակ",
      k_tools_group_utility: "Օգտակար", k_tool_password: "Գաղտնաբառերի գեներատոր",
      k_tool_notes: "Գրառումներ", k_tool_calculator: "Հաշվիչ", k_tool_shopping: "Գնումների ցանկ",
      k_tools_group_network: "Ցանց", k_tool_network: "Ցանց", k_tool_weather: "Եղանակ",
      k_tool_recorder: "Ձայնագրիչ", k_tool_stopwatch: "Վայրկյանաչափ",
      cap_tools: "18 գործիք հինգ կատեգորիայում",
      k_weather_default_city: "Երևան", k_weather_clouds: "Ամպամած",
      m_humidity: "Խոնավություն", m_wind: "Քամի", m_pressure: "Զգացվում է",
      k_weather_city_hint: "Քաղաք", k_weather_check: "Իմանալ եղանակը",
      cap_weather: "Եղանակ առանց API բանալու և Հայաստանի վայրերի ցանկով",
      k_settings_title: "Կարգավորումներ", k_section_appearance: "Ձևավորում",
      k_settings_theme: "Թեմա", theme_dark: "Մուգ",
      k_settings_schedule: "Ժամանակացույց", k_section_language: "Լեզու",
      k_settings_language: "Լեզու", k_section_ai: "AI օգնական",
      k_settings_provider: "Մատակարար", k_settings_model: "Մոդել",
      k_settings_api_key_hint: "API բանալի",
      k_settings_key_note: "Բանալին պահվում է միայն այս սարքում։",
      cap_settings: "Կարգավորումներ՝ ձևավորում, լեզու, AI, ծանուցումներ",
      k_notif_hot_title: "Մարտկոցը գերտաքանում է",
      m_notif_hot: "Ջերմաստիճանը՝ 43.2 °C։ Անջատե՛ք լիցքավորիչը։",
      k_notif_low_title: "Ցածր լիցք",
      m_notif_low: "Մնացել է 15%։ Միացրե՛ք լիցքավորիչը։",
      k_notif_80_title: "Ժամանակն է անջատել լիցքավորիչը",
      m_notif_80: "Լիցքը 80 % է։ Մարտկոցի երկարակեցության համար ավելի լավ է անջատել լիցքավորիչը։",
      m_widget_eta: "Մինչև 100%՝ 48 ր",
      cap_notif: "Ծանուցումներ, հիշեցումներ և վիջետ",
      feat_title: "Հնարավորություններ",
      feat_sub: "Այն ամենը, ինչ կարող է BatteryInfo՝ մարտկոցի կենդանի ցուցանիշներից մինչև AI վերլուծություն և արագ թարմացումներ։",
      f1_t: "Մարտկոցը իրական ժամանակում",
      f1_d: "Լիցք, ջերմաստիճան, լարում, հոսանք և լիցքավորման ցիկլեր՝ կենդանի։ Մինչև լրիվ լիցք մնացած ժամանակի գնահատումը գլխավոր էկրանին։",
      f2_t: "Պատմություն և հաշվետվություններ",
      f2_d: "24 ժամվա գրաֆիկներ, նվազ/առավ/միջին ամփոփում, պատմության արտահանում CSV և մարտկոցի հաշվետվություն AI վերլուծությամբ։",
      f3_t: "Ծանուցումներ և հիշեցումներ",
      f3_d: "Ցածր լիցքի և գերտաքացման զգուշացումներ, 80% և 100% ժամանակ անջատելու հիշեցումներ, կարգավորվող շեմեր։",
      f4_t: "Վիջետ և սալիկ",
      f4_d: "Մարտկոցի վիջետը գլխավոր էկրանի համար և սալիկը արագ կարգավորումների վարդակում՝ լիցքը և մնացած ժամանակը միշտ ձեռքի տակ։",
      f5_t: "AI օգնական",
      f5_d: "6 մատակարար (OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral), տեղական գիտելիքների բազա, զրույցի հիշողություն, ձայնային մուտք և պատասխանների հնչեցում։",
      f6_t: "Արագ թարմացումներ",
      f6_d: "GitHub թողարկումների ավտոմատ ստուգում, հասկանալի սխալներ, APK-ի ներբեռնում և տեղադրում հավելվածից, «Ինչ նոր է» պատուհան։ Բետա թարմացումները՝ միայն ձեր համաձայնությամբ, փոխանակիչը կարգավորումներում։",
      f7_t: "Ախտորոշում և խորհուրդներ",
      f7_d: "Ախտորոշման քարտ գերտաքացման կամ անոմալ վիճակի դեպքում, տեղական խորհուրդներ և «Հարցնել AI-ին» յուրաքանչյուր պարամետրի համար։",
      f8_t: "Գաղտնիություն և լոկալիզացիա",
      f8_d: "API բանալին պահվում է միայն սարքում (Android Keystore)։ Ինտերֆեյսը ամբողջովին ռուսերեն, անգլերեն և հայերեն, թեման՝ ըստ ժամանակացույցի։",
      tools_title: "Գործիքներ",
      tools_sub: "Հինգ կատեգորիա, 18 գործիք՝ առանց ավելորդ թույլտվությունների և երրորդ կողմի ծառայությունների։",
      k_tool_hardware: "Սարքավորումների թեստ", k_tool_steps: "Քայլաչափ",
      m_ping: "Ping", m_speed: "Արագություն", m_ip: "IP և Wi-Fi",
      k_tools_group_media: "Ձայն և ժամանակ", k_tool_breathing: "Շնչառություն",
      k_tools_group_data: "Տվյալներ", k_tool_export_csv: "Արտահանել պատմությունը CSV",
      k_tool_backup: "Պահուստային պատճեն", k_tool_restore: "Վերականգնել պահուստից",
      ai_title: "AI մատակարարներ",
      ai_note: "Սեփական բանալի յուրաքանչյուր մատակարարի համար՝ բանալու ստուգում, մոդելների ցանկի բեռնում, հրահանգներ բանալին ստանալու մասին հավելվածում։",
      dev_title: "Մշակում",
      dev_sub: "Մաքուր Android ՝ Kotlin-ով, առանց մեկ երրորդ կողմի գրադարանի — ամբողջ ինտերֆեյսը և գրաֆիկան գրված են ձեռքով։",
      dev_stack: "Տեխնոլոգիաներ և պահանջներ", dev_lang: "Լեզու", dev_sdk: "SDK",
      dev_jdk: "JDK", dev_gradle: "Gradle / AGP", dev_deps: "Կախույթներ",
      dev_none: "Չկա — միայն Android SDK", dev_ui: "Ինտերֆեյս",
      dev_ui_v: "Activity + սեփական View Canvas-ի վրա",
      dev_stats: "Վիճակագրություն", dev_s_lines: "տող Kotlin", dev_s_files: ".kt ֆայլ",
      dev_s_tools: "գործիք", dev_s_releases: "տարբերակ",
      dev_arch: "Ճարտարապետություն",
      arch_data: "մարտկոցի մոդելներ, պատմություն, GitHub API, կարգավորումներ, Keystore, ընդհանուր կոնֆիգ",
      arch_ai: "ChatClient և մատակարարներ՝ OpenAI, Gemini, Groq, OpenRouter, DeepSeek, Mistral",
      arch_ui: "էկրաններ, թեմաներ և լեզուներ, գործիքներ, վիջետ-գրաֆիկա",
      arch_update: "թողարկումների ստուգում և APK-ի տեղադրում",
      arch_alerts: "ծանուցումներ, սալիկ և մարտկոցի վիջետ",
      dev_struct: "Նախագծի կառուցվածք",
      dev_build: "Հավաքում և թողարկումներ",
      dev_build_local: "Տեղում", dev_build_ci: "Ավտոմատ (GitHub Actions)",
      ci_1: "Ուղարկե՛ք <code>v1.11.0</code> պիտակը պահոց։",
      ci_2: "Workflow-ը հավաքում և ստորագրում է release APK-ն։",
      ci_3: "Ստեղծվում է GitHub Release <code>BatteryInfo-&lt;տարբերակ&gt;.apk</code> ֆայլով։",
      ci_4: "Հավելվածը ինքն է գտնում թողարկումը և առաջարկում թարմացում։",
      dev_privacy: "Գաղտնիություն՝ API բանալին պահվում է միայն սարքում (Android Keystore) և ուղարկվում է միայն ընտրված AI մատակարարին։ Անալիտիկա չկա։ Ընդհանուր կարգավորումները համաժամանակվում են <code>app-config.json</code>-ով։",
      cl_title: "Տարբերակների պատմություն",
      cl_sub: "Յուրաքանչյուր տարբերակ՝ նշանավոր փոփոխություններով։ Ամբողջական ցանկը հասանելի է հավելվածում՝ Կարգավորումներ → Ինչ նոր է։",
      dl_title: "Տեղադրում",
      dl_sub: "BatteryInfo-ն տարածվում է APK-ով GitHub Releases-ի միջոցով։ Հավելվածը ինքն է ստուգում թարմացումները և տեղադրում դրանք։",
      dl_arch: "ARM64 / armv7", dl_size: "≈ 5 ՄԲ", dl_free: "Անվճար",
      dl_s1: "Բացե՛ք թողարկումների էջը GitHub-ում և ներբեռնե՛ք վերջին <code>BatteryInfo-&lt;տարբերակ&gt;.apk</code>-ն։",
      dl_s2: "Թույլատրե՛ք անհայտ աղբյուրներից տեղադրումը BatteryInfo-ի համար Android-ի կարգավորումներում։",
      dl_s3: "Տեղադրե՛ք APK-ն և բացե՛ք հավելվածը՝ մարտկոցի տվյալները անմիջապես հայտնվում են։",
      dl_s4: "Play Protect-ը կարող է զգուշացնել Play Market-ից դուրս APK տեղադրելու մասին՝ դա նորմալ է։",
      plans_ann_title: "Հայտարարություն",
      plans_ann: "Շնորհակալություն բոլոր նրանց, ովքեր օգտվում են մեր հավելվածներից։",
      plans_road_title: "Պլաններ",
      plans_road: "Առայժմ ալֆա տարբերակ է։ Մշակումները ընթացքի մեջ են, պլանում է ամբողջը մեկ հավելվածում միավորել։",
      plans_contact_title: "Կապ",
      footer_note: "Ստեղծված է Kotlin-ով առանց կախույթների · Android 7.0+ · RU / EN / HY",
      footer_top: "Վերև ↑",
      tag_major: "Ֆունկցիա", tag_minor: "Ֆիքս"
    }
  };

  /* -------------------------------------------------------
     CHANGELOG DATA (from app/src Changelog.kt + strings.xml)
  ------------------------------------------------------- */
  const CHANGELOG = [
    { v: "0.0.1", date: "08.12.2026", tag: "major", ru: [
        "Бета-обновления с вашего согласия: диалог при первом запуске, переключатель в настройках.",
        "Новая схема версий: стабильные 0.0.1, 0.0.2, 0.0.3…, бета-сборки 0.0.1-beta.N.",
        "Бета-версии больше не попадают в стабильный канал обновлений."
      ], en: [
        "Beta updates with your consent: a dialog on first launch, toggle in settings.",
        "New version scheme: stable 0.0.1, 0.0.2, 0.0.3…, beta builds 0.0.1-beta.N.",
        "Beta versions no longer appear in the stable update channel."
      ], hy: [
        "Բետա թարմացումներ ձեր համաձայնությամբ․ պատուհան առաջին գործարկման ժամանակ, փոխանակիչ կարգավորումներում։",
        "Նոր տարբերակների սխեմա․ կայուն 0.0.1, 0.0.2, 0.0.3…, բետա հավաքումներ 0.0.1-beta.N։",
        "Բետա տարբերակները այլևս չեն հայտնվում կայուն թարմացումների ալիքում։"
      ]
    },
    { v: "1.10.0", date: "06.12.2026", tag: "major", ru: [
        "Голосовой ввод стал умнее: при нечётком распознавании текст попадает в поле для проверки.",
        "Кнопка 🔊 в чате озвучивает последний ответ, повторное нажатие останавливает.",
        "Смена языка прямо в чате: напишите «смени язык на английский» или выберите из списка."
      ], en: [
        "Smarter voice input: uncertain recognition puts the text into the field for review.",
        "A 🔊 button in chat reads the last reply aloud; tap again to stop.",
        "Change the language right in the chat: type \"switch language to English\" or pick from the list."
      ], hy: [
        "Ավելի խելացի ձայնային մուտք․ ոչ ճշգրիտ ճանաչման դեպքում տեքստը դրվում է դաշտ՝ ստուգելու համար։",
        "Զրույցում 🔊 կոճակը բարձրաձայն կարդում է վերջին պատասխանը, կրկնակի սեղմումը կանգնեցնում է։",
        "Լեզուի փոփոխում ուղղակի զրույցում․ գրե՛ք «փոխիր լեզուն անգլերեն» կամ ընտրե՛ք ցանկից։"
      ] },
    { v: "1.9.2", date: "06.12.2026", tag: "major", ru: [
        "Главный экран переделан: плитки категорий сверху, блок батареи — отдельной секцией ниже.",
        "Каждая плитка открывает свою категорию со списком инструментов."
      ], en: [
        "Redesigned main screen: category tiles on top, battery block as a separate section below.",
        "Each tile opens its own category with the list of tools."
      ], hy: [
        "Գլխավոր էկրանը վերափոխվել՝ կատեգորիաների սալիկները վերևում, մարտկոցի բլոկը՝ առանձին բաժին՝ ներքևում։",
        "Յուրաքանչյուր սալիկ բացում է իր կատեգորիան՝ գործիքների ցանկով։"
      ] },
    { v: "1.9.1", date: "06.12.2026", tag: "minor", ru: ["Исправлена ошибка сборки."],
      en: ["Fixed a build error."], hy: ["Շինարարության սխալը ուղղվել է։"] },
    { v: "1.9.0", date: "06.12.2026", tag: "major", ru: [
        "Новый главный экран: карточки-категории (батарея, инструменты, сеть, звук, данные).",
        "Чат открывается круглой кнопкой снизу справа, настройки — шестерёнкой сверху справа.",
        "Админка стала настраиваемой: видимость блоков, пароль, приветствие, системный промпт.",
        "Общий конфиг через GitHub: настройки админа применяются у всех пользователей.",
        "Память инструментов: погода, калькулятор, пароли, сеть.",
        "Пользовательские настройки уведомлений: пороги заряда и температуры."
      ], en: [
        "New main screen: category cards (battery, tools, network, sound, data).",
        "Chat opens from a round button at the bottom right, settings from a gear at the top right.",
        "The admin panel is customizable: block visibility, password, greeting, system prompt.",
        "Shared config via GitHub: admin settings apply to all users.",
        "Tool memory: weather, calculator, passwords, network.",
        "User notification settings: charge and temperature thresholds."
      ], hy: [
        "Նոր գլխավոր էկրան՝ կատեգորիաների քարտեր (մարտկոց, գործիքներ, ցանց, ձայն, տվյալներ)։",
        "Զրույցը բացվում է ներքևի աջ կլոր կոճակով, կարգավորումները՝ վերևի աջ փոխանցիկով։",
        "Ադմին վահանակը դարձել է կարգավորվող՝ բլոկների տեսանելիություն, գաղտնաբառ, ողջույն, համակարգի հրահանգ։",
        "Ընդհանուր կոնֆիգ GitHub-ով՝ ադմինի կարգավորումները կիրառվում են բոլոր օգտվողների մոտ։",
        "Գործիքների հիշողություն՝ եղանակ, հաշվիչ, գաղտնաբառեր, ցանց։",
        "Ծանուցումների օգտվողական կարգավորումներ՝ լիցքի և ջերմաստիճանի շեմեր։"
      ] },
    { v: "1.8.7", date: "06.12.2026", tag: "major", ru: [
        "Погода: встроенный список городов Армении (Михайловка, Ташир, Ванадзор и др.) с реальными координатами.",
        "Если место не найдено, показываются примерные данные последнего места (или Еревана) с пометкой.",
        "Ошибки геолокации больше не ломают экран погоды."
      ], en: [
        "Weather: a built-in list of Armenian places (Mikhayelovka, Tashir, Vanadzor and others) with real coordinates.",
        "If a place is not found, approximate data for the last place (or Yerevan) is shown with a note.",
        "Location errors no longer break the weather screen."
      ], hy: [
        "Եղանակ՝ Հայաստանի բնակավայրերի ներկառուցված ցանկ (Միխայելովկա, Տաշիր, Վանաձոր և այլն) իրական կոորդինատներով։",
        "Եթե վայրը չի գտնվել, ցուցադրվում են վերջին վայրի (կամ Երևանի) մոտավոր տվյալները՝ նշումով։",
        "Գտնվելու վայրի սխալները այլևս չեն կոտրում եղանակի էկրանը։"
      ] },
    { v: "1.8.5", date: "06.12.2026", tag: "major", ru: [
        "Погода: новый экран с крупной температурой, иконкой и деталями; местоположение можно определить автоматически.",
        "Калькулятор: кнопочная клавиатура и предпросмотр результата."
      ], en: [
        "Weather: a new screen with a large temperature, icon and details; location can be detected automatically.",
        "Calculator: a button keypad with a result preview."
      ], hy: [
        "Եղանակ՝ նոր էկրան մեծ ջերմաստիճանով, պատկերակով և մանրամասներով; գտնվելու վայրը կարելի է որոշել ինքնաշխատ։",
        "Հաշվիչ՝ կոճակներով ստեղնաշար և արդյունքի նախադիտում։"
      ] },
    { v: "1.8.3", date: "06.12.2026", tag: "major", ru: [
        "Центр инструментов: датчики, компас, уровень, тест железа, шагомер.",
        "Генератор паролей, зашифрованные заметки, калькулятор, список покупок.",
        "Сеть: пинг, Wi-Fi, IP и проверка скорости; погода без API-ключа.",
        "Диктофон, секундомер, таймер и дыхательные упражнения.",
        "Экспорт истории батареи в CSV, резервная копия и восстановление.",
        "Плитка батареи в шторке, напоминание снять с зарядки на 80 % и 100 %.",
        "Озвучивание текста и голосовой ввод в чате. Тёмная тема по расписанию."
      ], en: [
        "Tools hub: sensors, compass, level, hardware test, step counter.",
        "Password generator, encrypted notes, calculator, shopping list.",
        "Network: ping, Wi-Fi, IP and speed test; weather without an API key.",
        "Voice recorder, stopwatch, timer and breathing exercises.",
        "Battery history CSV export, backup and restore.",
        "Battery quick settings tile, unplug reminder at 80% and 100%.",
        "Text-to-speech and voice input in chat. Scheduled dark theme."
      ], hy: [
        "Գործիքների կենտրոն՝ սենսորներ, կողմնացույց, մակարդակ, սարքավորումների թեստ, քայլաչափ։",
        "Գաղտնաբառերի գեներատոր, գաղտնագրված գրառումներ, հաշվիչ, գնումների ցանկ։",
        "Ցանց՝ ping, Wi-Fi, IP և արագության ստուգում; եղանակ առանց API բանալու։",
        "Ձայնագրիչ, վայրկյանաչափ, ժամաչափ և շնչառական վարժություններ։",
        "Մարտկոցի պատմության արտահանում CSV, պահուստային պատճեն և վերականգնում։",
        "Մարտկոցի սալիկը արագ կարգավորումներում, լիցքավորիչն անջատելու հիշեցում 80 % և 100 %։",
        "Տեքստի հնչեցում և ձայնային մուտք զրույցում։ Մուգ թեմա ըստ ժամանակացույցի։"
      ] },
    { v: "1.8.2", date: "06.12.2026", tag: "major", ru: [
        "«Спросить AI» при выделении текста на экранах приложения: ответ приходит сразу в чате.",
        "Метрики тока (мА) и циклов зарядки.",
        "Карточка диагностики при перегреве, низком заряде или аномальном состоянии батареи.",
        "Локальные советы по уходу за батареей. Отчёт о батарее с анализом через AI."
      ], en: [
        "Ask AI when selecting text on app screens: the answer arrives in chat right away.",
        "Current (mA) and charge cycle metrics.",
        "Diagnostics card on overheating, low battery or abnormal battery health.",
        "Local battery care tips. Battery report with AI analysis."
      ], hy: [
        "«Հարցնել AI-ին» հավելվածի էկրաններում տեքստ ընտրելիս՝ պատասխանը գալիս է զրույցում անմիջապես։",
        "Հոսանքի (մԱ) և լիցքավորման ցիկլերի ցուցանիշներ։",
        "Ախտորոշման քարտ գերտաքացման, ցածր լիցքի կամ մարտկոցի անոմալ վիճակի դեպքում։",
        "Մարտկոցի խնամքի տեղական խորհուրդներ։ Մարտկոցի հաշվետվություն AI վերլուծությամբ։"
      ] },
    { v: "1.8.0", date: "06.12.2026", tag: "major", ru: [
        "Системный промпт AI можно изменить в админ-панели.",
        "Чат помнит переписку 30 минут после выхода, AI получает контекст последних сообщений.",
        "Текст в чате можно выделять, копировать и задавать вопрос по фрагменту."
      ], en: [
        "The AI system prompt can be changed in the admin panel.",
        "Chat keeps the conversation for 30 minutes after you leave; AI receives the context of recent messages.",
        "Chat text can be selected, copied and questioned by fragment."
      ], hy: [
        "AI համակարգի հրահանգը կարելի է փոխել ադմին վահանակում։",
        "Զրույցը հիշվում է դուրս գալուց հետո 30 րոպե, AI-ն ստանում է վերջին հաղորդագրությունների համատեքստը։",
        "Զրույցի տեքստը կարելի է ընտրել, պատճենել և հարց տալ հատվածի մասին։"
      ] },
    { v: "1.7.0", date: "06.12.2026", tag: "major", ru: [
        "Выбор языка интерфейса: русский, английский, армянский.",
        "Полная локализация экранов, диалогов, уведомлений, виджета и справки.",
        "Настройки разделены на «Оформление», «Язык», «Обновления» и «AI-помощник»."
      ], en: [
        "Interface language selection: Russian, English, Armenian.",
        "Full localization of screens, dialogs, notifications, widget and help.",
        "Settings are split into «Appearance», «Language», «Updates» and «AI assistant»."
      ], hy: [
        "Ինտերֆեյսի լեզվի ընտրություն՝ ռուսերեն, անգլերեն, հայերեն։",
        "Էկրանների, երկխոսությունների, ծանուցումների, վիջետի և օգնության ամբողջական թարգմանություն։",
        "Կարգավորումները բաժանված են՝ «Ձևավորում», «Լեզու», «Թարմացումներ» և «AI օգնական»։"
      ] },
    { v: "1.6.0", date: "06.12.2026", tag: "major", ru: [
        "Уведомления о низком заряде и перегреве батареи.",
        "Оценка времени до полного заряда на главном экране.",
        "API-ключ хранится в зашифрованном виде (Android Keystore).",
        "Виджет батареи на рабочий стол. Кнопка проверки ключа и загрузка списка моделей."
      ], en: [
        "Notifications about low battery and overheating.",
        "Estimated time to full charge on the main screen.",
        "The API key is stored encrypted (Android Keystore).",
        "Battery widget for the home screen. Key check button and model list loading."
      ], hy: [
        "Ծանուցումներ մարտկոցի ցածր լիցքի և գերտաքացման մասին։",
        "Մինչև լրիվ լիցք մնացած ժամանակի գնահատում գլխավոր էկրանին։",
        "API բանալին պահվում է գաղտնագրված (Android Keystore)։",
        "Մարտկոցի վիջետը գլխավոր էկրանի համար։ Բանալու ստուգման կոճակ և մոդելների ցանկի բեռնում։"
      ] },
    { v: "1.5.0", date: "06.12.2026", tag: "major", ru: [
        "Кнопки быстрых действий в чате: «Что нового?», «Что планируется?», «Связаться с разработчиком», «API-ключи».",
        "После каждого ответа помощник предлагает три вероятных следующих вопроса.",
        "Окно «Что нового» после обновления и список последних 3 релизов."
      ], en: [
        "Quick action buttons in chat: «What's new?», «What is planned?», «Contact developer», «API keys».",
        "After each answer the assistant suggests three likely follow-up questions.",
        "«What's new» dialog after an update and a list of the last 3 releases."
      ], hy: [
        "Արագ գործողությունների կոճակներ զրույցում՝ «Ինչ նոր է?», «Ինչ է պլանավորվում?», «Կապվել մշակողի հետ», «API բանալիներ»։",
        "Յուրաքանչյուր պատասխանից հետո օգնականը առաջարկում է երեք հավանական հաջորդ հարց։",
        "«Ինչ նոր է» պատուհանը թարմացումից հետո և վերջին 3 թողարկումների ցանկը։"
      ] },
    { v: "1.4.0", date: "06.12.2026", tag: "major", ru: [
        "Точные сообщения об ошибках обновлений вместо «проверьте интернет».",
        "Настройка GitHub-репозитория и токена в админ-панели.",
        "Инструкции по получению API-ключей для 6 AI-провайдеров."
      ], en: [
        "Accurate update error messages instead of «check your internet».",
        "GitHub repository and token settings in the admin panel.",
        "API key instructions for 6 AI providers."
      ], hy: [
        "Թարմացումների սխալների ճշգրիտ հաղորդագրություններ «ստուգեք ինտերնետը»-ի փոխարեն։",
        "GitHub պահոցի և թոքենի կարգավորում ադմին վահանակում։",
        "API բանալիներ ստանալու հրահանգներ 6 AI մատակարարների համար։"
      ] },
    { v: "1.3.0", date: "05.12.2026", tag: "major", ru: [
        "Настройки: тема, обновления и AI-помощник в одном месте.",
        "Админ-панель скрыта за секретным словом в чате."
      ], en: [
        "Settings: theme, updates and AI assistant in one place.",
        "The admin panel is hidden behind a secret word in chat."
      ], hy: [
        "Կարգավորումներ՝ թեմա, թարմացումներ և AI օգնական մեկ տեղում։",
        "Ադմին վահանակը թաքնված է զրույցի գաղտնի բառի հետևում։"
      ] },
    { v: "1.2.0", date: "04.12.2026", tag: "major", ru: [
        "AI-помощник в чате.",
        "Контакты разработчика и админ-панель с PIN."
      ], en: [
        "AI assistant in chat.",
        "Developer contacts and a PIN-protected admin panel."
      ], hy: [
        "AI օգնական զրույցում։",
        "Մշակողի կապը և PIN-ով պաշտպանված ադմին վահանակը।"
      ] }
  ];

  /* -------------------------------------------------------
     STATE
  ------------------------------------------------------- */
  const root = document.documentElement;
  const STORE_LANG = "bi_lang";
  const STORE_THEME = "bi_theme";
  let lang = localStorage.getItem(STORE_LANG) || "ru";
  if (!I18N[lang]) lang = "ru";

  /* -------------------------------------------------------
     I18N APPLY
  ------------------------------------------------------- */
  function t(key) {
    return (I18N[lang] && I18N[lang][key]) || I18N.ru[key] || key;
  }

  function applyI18n() {
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      const val = t(key);
      if (val == null) return;
      // keep inline markup (e.g. <code>) when the translation contains it
      if (val.indexOf("<code") !== -1) el.innerHTML = val;
      else el.textContent = val;
    });
    root.lang = lang === "hy" ? "hy" : lang;

    // lang buttons active state
    document.querySelectorAll(".lang-switch button").forEach((b) => {
      b.classList.toggle("active", b.dataset.lang === lang);
    });

    renderTimeline();
    document.title =
      lang === "ru" ? "BatteryInfo — состояние аккумулятора в реальном времени"
      : lang === "en" ? "BatteryInfo — battery status in real time"
      : "BatteryInfo — մարտկոցի վիճակը իրական ժամանակում";
  }

  /* -------------------------------------------------------
     TIMELINE
  ------------------------------------------------------- */
  function renderTimeline() {
    const box = document.getElementById("timeline");
    if (!box) return;
    const tagMajor = t("tag_major");
    const tagMinor = t("tag_minor");

    box.innerHTML = CHANGELOG.map((e, i) => {
      const items = (e[lang] || e.ru).map((x) => `<li>${escapeHtml(x)}</li>`).join("");
      const tag = e.tag === "minor" ? tagMinor : tagMajor;
      return `
      <details class="tl-item"${i === 0 ? " open" : ""}>
        <summary class="tl-head">
          <span class="tl-ver">v${e.v}</span>
          <span class="tl-tag${e.tag === "minor" ? " minor" : ""}">${tag}</span>
          <span class="tl-date">${e.date}</span>
          <span class="tl-arrow">▶</span>
        </summary>
        <div class="tl-body"><ul>${items}</ul></div>
      </details>`;
    }).join("");
  }

  function escapeHtml(s) {
    return s.replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  /* -------------------------------------------------------
     THEME
  ------------------------------------------------------- */
  function applyTheme(mode) {
    root.setAttribute("data-theme", mode);
    localStorage.setItem(STORE_THEME, mode);
  }

  const savedTheme = localStorage.getItem(STORE_THEME);
  applyTheme(savedTheme || "dark");

  document.getElementById("themeBtn").addEventListener("click", () => {
    applyTheme(root.getAttribute("data-theme") === "dark" ? "light" : "dark");
  });

  /* -------------------------------------------------------
     LANGUAGE SWITCH
  ------------------------------------------------------- */
  document.querySelectorAll(".lang-switch button").forEach((btn) => {
    btn.addEventListener("click", () => {
      lang = btn.dataset.lang;
      localStorage.setItem(STORE_LANG, lang);
      applyI18n();
    });
  });

  /* -------------------------------------------------------
     BURGER MENU
  ------------------------------------------------------- */
  const burger = document.getElementById("burger");
  const nav = document.querySelector(".nav");
  burger.addEventListener("click", () => nav.classList.toggle("open"));
  nav.addEventListener("click", (e) => {
    if (e.target.tagName === "A") nav.classList.remove("open");
  });

  /* -------------------------------------------------------
     SCROLL PROGRESS
  ------------------------------------------------------- */
  const bar = document.getElementById("progressBar");
  function onScroll() {
    const h = document.documentElement;
    const max = h.scrollHeight - h.clientHeight;
    bar.style.width = (max > 0 ? (h.scrollTop / max) * 100 : 0) + "%";
  }
  document.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  /* -------------------------------------------------------
     REVEAL ON SCROLL
  ------------------------------------------------------- */
  const io = new IntersectionObserver(
    (entries) => {
      entries.forEach((en) => {
        if (en.isIntersecting) {
          en.target.classList.add("visible");
          io.unobserve(en.target);
        }
      });
    },
    { threshold: 0.12 }
  );
  document.querySelectorAll(".reveal").forEach((el) => io.observe(el));

  /* -------------------------------------------------------
     CURSOR GLOW
  ------------------------------------------------------- */
  const glow = document.querySelector(".cursor-glow");
  if (glow && window.matchMedia("(pointer: fine)").matches) {
    document.addEventListener(
      "mousemove",
      (e) => {
        glow.style.left = e.clientX + "px";
        glow.style.top = e.clientY + "px";
      },
      { passive: true }
    );
  }

  /* -------------------------------------------------------
     PHONE TILT (hero)
  ------------------------------------------------------- */
  const tilt = document.querySelector("[data-tilt]");
  if (tilt && window.matchMedia("(pointer: fine)").matches) {
    const parent = tilt.parentElement;
    parent.addEventListener("mousemove", (e) => {
      const r = parent.getBoundingClientRect();
      const x = (e.clientX - r.left) / r.width - 0.5;
      const y = (e.clientY - r.top) / r.height - 0.5;
      tilt.style.transform = `perspective(900px) rotateY(${x * 10}deg) rotateX(${-y * 10}deg)`;
      tilt.style.transition = "transform .08s linear";
    });
    parent.addEventListener("mouseleave", () => {
      tilt.style.transition = "transform .6s cubic-bezier(.2,.8,.3,1)";
      tilt.style.transform = "perspective(900px) rotateY(0) rotateX(0)";
    });
  }

  /* -------------------------------------------------------
     INIT
  ------------------------------------------------------- */
  applyI18n();
})();
