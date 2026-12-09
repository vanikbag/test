# BatteryInfo

Android-приложение для наблюдения за аккумулятором: заряд, температура, напряжение,
история, прогнозы, уведомления, виджет и набор инструментов. Плюс статический
сайт-лендинг и скрытая админ-панель на GitHub Pages.

## Требования

- JDK 17
- Android SDK (compileSdk 34, build-tools для API 34)
- Gradle wrapper уже в репозитории (`./gradlew` / `gradlew.bat`)

`local.properties` с путём к SDK создаётся автоматически Android Studio или вручную:

```properties
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

## Сборка

```bash
# debug
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug

# release (нужны переменные окружения подписи)
KEYSTORE_PATH=release.keystore \
KEYSTORE_PASSWORD=... \
KEY_ALIAS=... \
KEY_PASSWORD=... \
./gradlew assembleRelease
```

APK: `app/build/outputs/apk/debug/app-debug.apk` и
`app/build/outputs/apk/release/app-release.apk`.

Без `KEYSTORE_PATH` release-сборка подписывается debug-ключом. Такой APK
нельзя обновить поверх релизного — для публикации всегда задавайте переменные
подписи.

## Структура

```
app/src/main/java/com/example/batteryinfo/
  data/      настройки, история, прогнозы, remote config, GitHub API
  ui/        экраны, тема, инструменты, справка
  ai/        клиенты AI-провайдеров и чат
  alerts/    уведомления, будильники, плитка
  update/    проверка обновлений и установка APK
  widget/    виджет главного экрана
app/src/main/res/   строки RU/EN/HY, темы, иконки
website/            лендинг (index.html, script.js, style.css)
```

## Версии и релизы

- Текущая версия: `0.0.2-beta.9` (versionCode 36).
- Стабильные версии: `0.0.1`, `0.0.2`, …; беты: `0.0.2-beta.N`.
- Тег с дефисом публикуется как pre-release и не попадает в стабильный канал.
- CI: `.github/workflows/android-debug.yml` (сборка), `release.yml` (APK по тегу),
  `pages.yml` (сайт).

## Безопасность

- API-ключ и GitHub-токен шифруются ключом Android Keystore.
- `allowBackup="false"` — настройки не попадают в автобэкап.
- Не коммитьте `credentials/`, `*.jks`, `*.keystore`, `password.txt` — они в `.gitignore`.
- Пароль админки хранится хэшем; смените дефолтный `admin` перед публикацией.

## Лицензия

Не указана. Добавьте `LICENSE`, если планируете открытое распространение.
