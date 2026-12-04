# Окружения SportSauce

| Сборка | API | Сайт |
|---|---|---|
| Dev | `https://api-dev.sportsauce.ru` | `https://dev.sportsauce.ru` |
| Prod | `https://api.sportsauce.ru` | `https://sportsauce.ru` |

Android выбирает окружение через flavor. Desktop и Web выбирают его через `-Psportsauce.env=dev`; по умолчанию используется Prod. Выбор окружения действует и для оптимизированных сборок. Предполагается одна сборка Dev и одна Prod на устройство.

## Версия приложения

`versionName` и `versionCode` в `gradle/libs.versions.toml` общие для Dev и Prod на Android, Desktop и Web. Локальная сборка и CI берут версию из выбранной ревизии. В приложении Dev показывает `2.1.0-dev`, Prod показывает `2.1.0`. Оба показывают номер сборки `10425`.

Собирай Dev и Prod из одной ревизии, чтобы проверить одно и то же изменение с обоими API. Обычные запуски из IDE используют текущий номер. Перед проверкой обновления или новым публичным выпуском увеличь `versionCode` и при необходимости поменяй `versionName`. [Порядок публичного выпуска](.github/SELF_UPDATE_RELEASE.md).

## Локальный запуск

Для первого запуска Dev достаточно выбрать вариант в IDE. Android использует стандартный debug-ключ, если постоянный Dev keystore ещё не настроен. Desktop и Web берут окружение из Run-конфигурации.

- В Android Studio выбери **devGithubDebug** в Build Variants и запусти Android-приложение. Конфигурация **Android Dev** запускает активный вариант приложения. Если подключено несколько устройств, выбери нужное в IDE.
- Idea Run-конфигурации **Desktop Dev**, **Desktop Prod**, **Web Dev** и **Web Prod** находятся в `.run`. Web Dev использует порт 8081, Web Prod — 8080.

### Файлы конфигурации

Создай в корне проекта `secrets.properties` для Prod и `secrets.dev.properties` для Dev. Оба файла исключены из Git. Gradle читает их напрямую и использует одинаковые имена полей. KMP генерирует общую конфигурацию обоих окружений, поэтому для Gradle Sync нужны оба файла. Версия общая и задаётся в `gradle/libs.versions.toml`.

**`secrets.properties`**

```properties
com.sportsauce.api.path=https://api.sportsauce.ru
com.sportsauce.website=https://sportsauce.ru
com.sportsauce.guest.profile=https://raw.githubusercontent.com/MarketTwits/Sportsouce/52c1463c324f6ce67810c12f5d239020a24217c1/.github/content/guest-profile.json
```

**`secrets.dev.properties`**

```properties
com.sportsauce.api.path=https://api-dev.sportsauce.ru
com.sportsauce.website=https://dev.sportsauce.ru
com.sportsauce.guest.profile=https://raw.githubusercontent.com/MarketTwits/Sportsouce/dev/.github/content/guest-profile.json
```

Для Android Prod Release сохрани существующие `tracer.application.token`, `tracer.plugin.token`, `storePassword64`, `keyAlias64` и `keyPassword64` в `secrets.properties`. Добавь `storeFile=key-store.jks`, если этот keystore лежит в корне. Старые `com.sportsauce.api.path.prod` и `com.sportsauce.api.path.dev` заменяются полем `com.sportsauce.api.path` в файле соответствующего окружения. Для Android Dev добавь подпись по инструкции ниже, когда понадобится постоянный ключ.

Для Android Dev Release поля подписи и Tracer находятся в том же `secrets.dev.properties`. С пустыми `storeFile` и токенами локальный APK подписывается debug-сертификатом, Tracer выключен. Для отчётов Dev укажи оба токена отдельного проекта Tracer, привязанного к `com.markettwits.sportsouce.dev`.

Сайт из `com.sportsauce.website` используется для клиентских ссылок на старты, заказы, контакты, оплату, конфиденциальность и страховку. Для ссылок на товары и Android App Links магазина клиент добавляет `shop.` к хосту сайта. Это даёт `shop.sportsauce.ru` для Prod и `shop.dev.sportsauce.ru` для Dev. Ссылку на форму оплаты из ответа API клиент открывает в исходном виде. CDN и imgproxy для публичных фотографий общие для обоих окружений.

### Адреса для GitHub Actions

В **Settings → Secrets and variables → Actions → Secrets** через **New repository secret** добавь `SPORTSAUCE_PROD_CONFIG` и `SPORTSAUCE_DEV_CONFIG`. В каждый секрет входят три строки с адресами из соответствующего файла. CI создаёт из них те же два файла перед Gradle и дописывает учётные данные Android или macOS из отдельных GitHub Secrets.

```sh
awk '/^com\.sportsauce\.(api\.path|website|guest\.profile)=/' secrets.properties | gh secret set SPORTSAUCE_PROD_CONFIG --repo MarketTwits/Sportsouce
awk '/^com\.sportsauce\.(api\.path|website|guest\.profile)=/' secrets.dev.properties | gh secret set SPORTSAUCE_DEV_CONFIG --repo MarketTwits/Sportsouce
```

## Пакеты

**Build Dev** в GitHub Actions принимает текущую ветку или тег и платформу. Подписанный APK и Desktop-инсталляторы сохраняются в артефактах запуска. Встроенный поиск обновлений в этих Dev-пакетах отключён. Официальные версии публикуются через отдельный workflow выпуска.

Примеры локальной упаковки:

```sh
./gradlew :instances:app-android:assembleDevGithubRelease
./gradlew :instances:app-desktop:packageReleaseDmg -Psportsauce.env=dev
./gradlew :instances:app-browser:jsBrowserDistribution -Psportsauce.env=dev
```

Запускай упаковку Desktop на целевой ОС. Для Windows используются `packageReleaseExe` и `packageReleaseMsi`, для Linux — `packageReleaseDeb`.

Для локальной работы с Web используй Dev на `http://localhost:8081`. Prod API разрешает запросы с `https://sportsauce.ru`. Чтобы Web работал локально с Prod API или на GitHub Pages, на стороне Prod API нужно добавить соответствующие origin, `http://localhost:8080` и `https://markettwits.github.io`.

## Локальная проверка обновления

Добавь `updates.localPort=8765` в `secrets.dev.properties`, затем собери и установи Dev. Для Desktop выбери Dev через `-Psportsauce.env=dev`. Для второго пакета увеличь `versionCode` в каталоге, например с `10425` до `10426`, и собери его с тем же портом, подписью и идентификатором. Скопируй первый установщик вне `build`, если следующая Gradle-сборка заменяет выходной каталог. После теста убери `updates.localPort`, чтобы следующая сборка использовала обычный режим Dev.

Передай путь к новому пакету из этой же ревизии. Скрипт берёт версию из каталога и складывает пакеты в `tmp/dev-update`. Для Android APK и Windows EXE используется исходное имя файла от Gradle. На macOS скрипт сверяет версию внутри DMG. Для пакета из другой ревизии передай `--version` в формате `versionName.versionCode`.

```sh
python3 .github/scripts/prepare_dev_update.py android /path/to/Sportsauce-2.1.0-dev-10426.apk
python3 .github/scripts/prepare_dev_update.py macos-arm64 '/path/to/SportSauce Dev-2.1.0.dmg'
python3 -m http.server 8765 --bind 127.0.0.1 --directory tmp/dev-update
```

На Android перед открытием «Проверить обновления» пробрось loopback по ADB.

```sh
adb -s SERIAL reverse tcp:8765 tcp:8765
```

Через меню приложения запусти проверку, скачай пакет, подтверди установку и заново открой Dev. Проверь новый номер сборки и сохранение сессии, затем открой соседний Prod. Desktop предлагает открыть проверенный инсталлятор и требует подтверждения от пользователя. После проверки останови временный сервер и убери проброс.

```sh
adb -s SERIAL reverse --remove tcp:8765
```

## Постоянная подпись Android Dev и Build Dev

1. Создай отдельный **Dev keystore** вне репозитория и сохрани резервную копию. Этот же файл используй в Android Studio и GitHub Actions, чтобы обновлять одну установку Dev. `keytool` попросит пароль интерактивно.

   ```sh
   mkdir -p "$HOME/.android"
   keytool -genkeypair -storetype PKCS12 -keystore "$HOME/.android/sportsauce-dev.p12" \
     -alias sportsauce-dev -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Открой `secrets.dev.properties` в корне проекта. Укажи полный путь без `~` или путь относительно корня проекта. Поля с суффиксом `64` заполни Base64 от исходных значений, как в Prod. Для PKCS12 из примера пароль хранилища и ключа одинаковый.

   ```properties
   storeFile=/absolute/path/to/sportsauce-dev.p12
   storePassword64=<Base64 от пароля хранилища>
   keyAlias64=c3BvcnRzYXVjZS1kZXY=
   keyPassword64=<Base64 от пароля ключа>

   tracer.application.token=
   tracer.plugin.token=
   ```

   Если ранее добавил `SPORTSAUCE_DEV_*` в `~/.gradle/gradle.properties`, перенеси значения в `secrets.dev.properties` и убери старые свойства. Если в `secrets.dev.properties` заданы только адреса, Android использует debug-ключ.

   Для локальной установки поверх CI выбери ревизию, в которой `versionCode` не ниже номера на устройстве. Если Dev уже установлен со стандартным debug-сертификатом, переход на постоянный сертификат требует разовой переустановки со сбросом данных Dev.

3. Для Android в **Build Dev** добавь четыре repository secrets в GitHub → **Settings → Secrets and variables → Actions**.

   | GitHub secret | Что передать |
   |---|---|
   | `SPORTSAUCE_DEV_KEYSTORE_BASE64` | Содержимое `sportsauce-dev.p12` в Base64 |
   | `SPORTSAUCE_DEV_STORE_PASSWORD` | Пароль хранилища |
   | `SPORTSAUCE_DEV_KEY_ALIAS` | `sportsauce-dev` |
   | `SPORTSAUCE_DEV_KEY_PASSWORD` | Пароль ключа |

   Workflow сам создаёт `secrets.dev.properties` на runner. Пароли и alias в GitHub Secrets задаются исходными значениями, workflow кодирует их для файла.
   Чтобы включить Tracer в Dev APK из CI, также добавь оба секрета `SPORTSAUCE_DEV_TRACER_APPLICATION_TOKEN` и `SPORTSAUCE_DEV_TRACER_PLUGIN_TOKEN` от проекта Dev.

   Если используешь `gh`, можно записать файл в secret напрямую из терминала без вывода Base64.

   ```sh
   base64 < "$HOME/.android/sportsauce-dev.p12" | gh secret set SPORTSAUCE_DEV_KEYSTORE_BASE64 --repo MarketTwits/Sportsouce
   ```

   После добавления workflow в default branch `dev` открой **Actions → Build Dev → Run workflow** и выбери платформу. Для сборки только Desktop эти четыре секрета не требуются.

### Системные ссылки Android Dev

Чтобы ссылки сайта и магазина открывались сразу в Dev-приложении, добавь запись для `com.markettwits.sportsouce.dev` в `/.well-known/assetlinks.json` на обоих хостах, `dev.sportsauce.ru` и `shop.dev.sportsauce.ru`. Возьми SHA-256 из APK, подписанного постоянным Dev keystore.

```sh
apksigner verify --print-certs /path/to/signed-dev.apk
```

Запись для добавления в существующий массив. Подставь SHA-256 в формате `AA:BB:…`.

```json
{
  "relation": ["delegate_permission/common.handle_all_urls"],
  "target": {
    "namespace": "android_app",
    "package_name": "com.markettwits.sportsouce.dev",
    "sha256_cert_fingerprints": ["<SHA-256 постоянного Dev-сертификата>"]
  }
}
```

## Prod, Tracer и Web

- **Tracer.** Debug-варианты собираются с выключенным Tracer. Release включает его при наличии обоих токенов в файле своего окружения. Для Prod Release в CI используются `TRACER_APPLICATION_TOKEN` и `TRACER_PLUGIN_TOKEN`, для Dev Release предусмотрена отдельная пара Dev-секретов. CI сверяет состояние, идентификатор приложения и токен с конфигурацией. Для APK проверка включает ресурсы после shrink. Загруженный mapping можно проверить в карточке сборки соответствующего проекта Tracer.
- **Web.** Dev API разрешает `http://localhost:8081`. При проверке Prod API 1 декабря 2026 года preflight на `/start` и `/photo-archive/starts` для `https://markettwits.github.io` и `http://localhost:8080` возвращал 204 без `Access-Control-Allow-Origin`. Для работы Prod Web с этих адресов нужен allowlist на стороне Prod API. Публичный Pages работает на origin `https://markettwits.github.io`; путь `/Sportsouce/` к origin не относится. `https://sportsauce.ru` в проверке разрешён.
- **Подпись macOS.** Для Developer ID и нотариализации используй `mac.sign`, `mac.sign.identity`, `mac.sign.keychain`, `mac.notary.appleId`, `mac.notary.password` и `mac.notary.teamId` в файле своего окружения. Без этих параметров macOS Dev DMG использует ad-hoc подпись. Prod workflow переносит существующие GitHub Secrets `SPORTSAUCE_MAC_*` в `secrets.properties` на runner. Windows и Linux проверяются заданиями Build Dev.
