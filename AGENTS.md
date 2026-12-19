# AGENTS.md

Руководство для AI-агентов и разработчиков, работающих с этим репозиторием
(VkEducation — учебный Android-магазин приложений). Перед изменениями прочитайте
[`docs/architecture.md`](docs/architecture.md).

## Проект и стек

- Один Gradle-модуль `:app`, package `io.mmaltsev.vkeducation`, minSdk 26, target/compileSdk 35.
- Kotlin 2.2.10, Jetpack Compose (BOM 2024.09.00, Material 3), Activity Compose.
- Hilt 2.57.2 (kapt) для DI, ViewModel + StateFlow, корутины.
- Retrofit 3 + kotlinx.serialization, Room 2.8.3, Coil 3.3.0.
- Версии зависимостей — только в [`gradle/libs.versions.toml`](gradle/libs.versions.toml),
  подключение — в [`app/build.gradle.kts`](app/build.gradle.kts).
- Каталог `Samples/` — отдельные учебные примеры, не входит в сборку приложения;
  не трогайте его без необходимости.

## Архитектура и правила по слоям

Подробное описание — в [`docs/architecture.md`](docs/architecture.md). Кратко:

- `presentation` — Compose-экраны, ViewModel, UI-состояния и события. Не импортирует
  `data` и `di` напрямую; работает с `domain`-моделями и use case'ами.
- `domain` — модели, интерфейсы репозиториев, use case'ы. Без Android-зависимостей
  (кроме `kotlinx.coroutines.flow.Flow`).
- `data` — DTO, мапперы, Retrofit-API, Room-сущности/DAO/БД, реализации репозиториев.
  Реализует интерфейсы из `domain`.
- `di` — Hilt-модули (`di/AppModule.kt`). Новые репозитории, API, use case'ы
  регистрируйте там; ViewModel получают зависимости через `@HiltViewModel` +
  `@Inject constructor`.

## Стиль кода

- Kotlin official style (`kotlin.code.style=official`), отступ 4 пробела, импорты
  без `*`, неиспользуемые импорты удаляйте.
- Имена файлов и классов — как в существующем коде: `AppDetailsState.kt`,
  `AppDetailsViewModel`, `ScreenshotsList`. Один публичный класс/интерфейс на файл.
- Compose: функции `PascalCase`, параметр `modifier: Modifier = Modifier`
  последним из обязательных, у публичных компонентов — `@Preview` (private).
- UI-состояния экрана — `sealed interface`/`data class` с `@Immutable` в
  `presentation/<экран>/`, одноразовые события — `sealed interface` + `Channel`
  (как `AppDetailsEvent`).
- ViewModel: состояние только через `MutableStateFlow` + `asStateFlow()`, обновление
  через `update { }`; корутины — в `viewModelScope`, `CancellationException`
  пробрасывайте, остальные ошибки переводите в состояние ошибки.
- Тексты интерфейса — только на русском и только через `stringResource` из
  `app/src/main/res/values/strings.xml` (никаких литералов в Compose).
- Комментарии — на русском, только там, где код неочевиден. Не логируйте
  персональные данные и токены.
- Не добавляйте новые библиотеки без необходимости; если добавляете — версия в
  `libs.versions.toml`, зависимость в `app/build.gradle.kts`.
- Не рефакторьте несвязанный код и не меняйте форматирование чужих файлов.

## Коммиты и ветки

- Работайте в отдельной ветке от `main`: `feature/<краткое-имя>`,
  `fix/<краткое-имя>`.
- Сообщение коммита — на русском, в повелительном наклонении, до ~72 символов,
  без точки в конце: `Добавить полноэкранный просмотр снимков`.
- Один коммит — одно логическое изменение (код, документация, тесты — можно
  разделить на несколько коммитов).
- В коммит не попадают `local.properties`, `build/`, `.gradle/`, `.idea/`
  (кроме уже отслеживаемых файлов), APK и секреты.
- Перед коммитом убедитесь, что сборка и тесты проходят (см. ниже).

## Проверка изменений

Все команды — из корня репозитория. На Windows используйте `gradlew.bat`, на
Linux/macOS — `./gradlew`.

### Окружение

Нужен JDK 17–21 (JDK 25 с Gradle 8.11.1 не работает). В этом окружении JDK 21
лежит в `C:\Program Files\Android\openjdk\jdk-21.0.8`, Android SDK — в
`%LOCALAPPDATA%\Android\Sdk`.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\openjdk\jdk-21.0.8"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

### Сборка

```powershell
.\gradlew.bat assembleDebug
```

APK: `app\build\outputs\apk\debug\app-debug.apk`.

### Модульные тесты

```powershell
.\gradlew.bat testDebugUnitTest
```

Отчёт: `app\build\reports\tests\testDebugUnitTest\index.html`. Для запуска одного
класса добавьте `--tests "io.mmaltsev.vkeducation.presentation.appdetails.ScreenshotViewerStateTest"`.

### Проверка экрана на эмуляторе

```powershell
# список AVD
& "$env:ANDROID_HOME\emulator\emulator.exe" -list-avds

# запуск эмулятора (пример для Resizable_Experimental)
Start-Process "$env:ANDROID_HOME\emulator\emulator.exe" -ArgumentList "-avd", "Resizable_Experimental"

# дождаться загрузки устройства
& "$env:ANDROID_HOME\platform-tools\adb.exe" wait-for-device
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell getprop sys.boot_completed

# установить и запустить приложение
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r "app\build\outputs\apk\debug\app-debug.apk"
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n "io.mmaltsev.vkeducation/.presentation.MainActivity"

# логи приложения
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -s AppDetailsViewModel AndroidRuntime
```

- Телефон и планшет: используйте AVD с профилем телефона и планшета (или
  поверните экран: `adb shell settings put system user_rotation 1` / `0`).
- Снимок экрана: `adb exec-out screencap -p > screen.png`.
- Системная кнопка «Назад»: `adb shell input keyevent KEYCODE_BACK`.
- Ошибку загрузки снимка проверяйте с отключённой сетью или недоступным URL.

Перед завершением задачи проверьте затронутые сценарии вручную на эмуляторе
(телефон и планшет) и приложите результаты проверки в описание PR.

## Документация

- Меняете архитектуру, поток данных или DI — обновите `docs/architecture.md` и
  ссылки на исходники в нём.
- Требования к новой функциональности и критерии приёмки — в `specs/<фича>.md`
  (например, [`specs/screenshot-viewer.md`](specs/screenshot-viewer.md)).
- Для подготовки Pull Request используйте навык
  [`.agents/skills/create-pr/SKILL.md`](.agents/skills/create-pr/SKILL.md).
