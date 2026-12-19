# Архитектура VkEducation

Документ описывает фактическое устройство проекта на ветке
`feature/screenshot-viewer`. Все утверждения можно сверить по ссылкам на
исходники (пути относительно корня репозитория).

## 1. Общая картина

- Одномодульное Android-приложение `:app` (`io.mmaltsev.vkeducation`), UI на
  Jetpack Compose + Material 3. Стек и версии — [`gradle/libs.versions.toml`](../gradle/libs.versions.toml),
  подключение зависимостей — [`app/build.gradle.kts`](../app/build.gradle.kts).
- Точка входа процесса — `Application`-класс [`App`](../app/src/main/java/io/mmaltsev/vkeducation/App.kt)
  с `@HiltAndroidApp`; он зарегистрирован в [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml)
  (`android:name=".App"`).
- Единственная Activity — [`MainActivity`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/MainActivity.kt)
  (`@AndroidEntryPoint`). Она включает edge-to-edge и в `setContent` показывает
  `VkEducationTheme { AppDetailsScreen() }`.
- Навигационной библиотеки пока нет: `MainActivity` сразу открывает карточку
  приложения (`AppDetailsScreen`), а кнопка «Назад» в тулбаре карточки —
  заглушка, показывающая snackbar «В процессе разработки».
  Полноэкранный просмотр снимков — это состояние той же карточки, а не отдельный
  экран/маршрут (см. раздел 5).

## 2. Пакеты и их ответственность

Код лежит в `app/src/main/java/io/mmaltsev/vkeducation/`.

| Пакет | Ответственность | Ключевые файлы |
|---|---|---|
| `presentation` | Compose-UI, ViewModel, UI-состояния и события, тема. Не знает о `data` и `di` напрямую: получает use case'ы через Hilt и работает с `domain`-моделями. | [`MainActivity`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/MainActivity.kt), [`AppDetailsScreen`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsScreen.kt), [`AppDetailsViewModel`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsVIewModel.kt), [`AppDetailsState`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsState.kt), [`ScreenshotViewerState`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotViewerState.kt) |
| `domain` | Чистые бизнес-модели и контракты: модели `AppDetails`, `Category`, `SimilarApp`; интерфейсы репозиториев; use case'ы, которые вызывает ViewModel. Не зависит от Android SDK и от `data`. | [`AppDetails`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/AppDetails.kt), [`AppDetailsRepository`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/AppDetailsRepository.kt), [`GetAppDetailsUseCase`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/GetAppUseCase.kt), [`GetSimilarAppsUseCase`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/GetSimilarAppsUseCase.kt), [`SimilarAppsRepository`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/SimilarAppsRepository.kt) |
| `data` | Реализация контрактов `domain`: Retrofit-API, DTO, мапперы DTO↔domain и domain↔Room-entity, Room (БД, DAO, сущности), репозитории. | [`AppDetailsRepositoryImpl`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsRepositoryImpl.kt), [`AppApi`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppApi.kt), [`AppDetailsDto`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsDto.kt), [`AppDetailsMapper`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsMapper.kt), [`SimilarAppsRepositoryImpl`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppsRepositoryImpl.kt), [`AppDatabase`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/local/AppDatabase.kt) |
| `di` | Сборка графа зависимостей Hilt: Retrofit, API, Room, мапперы, реализации репозиториев, use case'ы. | [`AppModule`](../app/src/main/java/io/mmaltsev/vkeducation/di/AppModule.kt) |

Важно: реализации репозиториев помечены и `@Inject constructor`, и при этом
создаются вручную в `AppModule` (`provideAppDetailsRepository`,
`provideSimilarAppsRepository`). Фактически используется вариант из модуля —
именно он передаёт зависимости в конструктор. При добавлении новых
репозиториев придерживайтесь стиля `AppModule`.

## 3. Как карточка приложения получает данные

Последовательность вызовов от запуска до отрисовки карточки:

1. **Старт.** [`MainActivity.onCreate`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/MainActivity.kt#L13-L21)
   вызывает `setContent { VkEducationTheme { AppDetailsScreen() } }`.
2. **Получение ViewModel.** В [`AppDetailsScreen`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsScreen.kt#L23-L28)
   `hiltViewModel<AppDetailsViewModel>()` создаёт ViewModel через Hilt, а
   `val state by viewModel.state.collectAsState()` подписывается на её состояние.
3. **Загрузка.** [`AppDetailsViewModel.init`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsVIewModel.kt#L34-L36)
   вызывает `getAppDetails()`. Метод отменяет предыдущую загрузку и запускает
   корутину в `viewModelScope`, внутри которой сразу выставляет
   `AppDetailsState.Loading`, а затем:
   - получает похожие приложения: `getSimilarAppsUseCase()` →
     [`GetSimilarAppsUseCase`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/GetSimilarAppsUseCase.kt) →
     [`SimilarAppsRepositoryImpl`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppsRepositoryImpl.kt) →
     [`SimilarAppsApi`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppsApi.kt)
     (сейчас это класс-заглушка, возвращающий захардкоженный список из 15
     `SimilarAppDto`) → [`SimilarAppMapper`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppMapper.kt)
     → `List<SimilarApp>`;
   - подписывается на `getAppDetailsUseCase("fa2e31b8-1234-4cf7-9914-108a170a1b01")`
     → [`GetAppDetailsUseCase`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/GetAppUseCase.kt)
     → [`AppDetailsRepositoryImpl.getAppDetails`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsRepositoryImpl.kt#L20-L34).
4. **Репозиторий: кэш и сеть.** `AppDetailsRepositoryImpl.getAppDetails(id)`
   берёт `Flow` из Room: [`AppDetailsDao.getAppDetails`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/local/AppDetailsDao.kt#L11-L12)
   (`SELECT * FROM app_details WHERE id = :id`). В `map`:
   - если сущность уже есть в БД — `AppDetailsEntityMapper.toDomain(entity)`;
   - если нет (`null`) — запрос в сеть
     [`AppApi.getAppDetails`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppApi.kt#L7-L8)
     (`GET catalog/{id}`, базовая URL `http://185.103.109.134` из `AppModule`) →
     `AppDetailsDto` → [`AppDetailsMapper.toDomain`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsMapper.kt)
     → `AppDetails` → [`AppDetailsEntityMapper.toEntity`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/local/AppDetailsEntityMapper.kt)
     → `dao.insertAppDetails(entity)` в `Dispatchers.IO` → возвращается `domain`.
   - После вставки Room инвалидирует запрос и `Flow` эмитит уже сохранённую
     сущность; она снова проходит через `AppDetailsEntityMapper.toDomain`.
   - В ответе API (`AppApi.getAppDetails`) список снимков приходит в поле
     `screenshotUrlList`; в [`AppDetailsDto`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsDto.kt)
     оно сопоставлено свойству `screenshots` через `@SerialName("screenshotUrlList")`.
   - Список снимков хранится в строковой колонке `AppDetailsEntity.screenshots`
     (URL'ы, разделённые `\n`): маппер сериализует `AppDetails.screenshotUrlList`
     в `toEntity` и восстанавливает в `toDomain`. Без этого кэш терял снимки
     (`screenshots = null`), и после ответа Room карточка оставалась без них.
5. **Состояние.** На каждую эмиссию `Flow` ViewModel собирает
   `AppDetailsState.Content(appDetails, similarApps, descriptionCollapsed, screenshotViewer)`,
   сохраняя `descriptionCollapsed` и открытый просмотр снимков, если список URL
   не изменился. Любое исключение (кроме `CancellationException`) переводит
   состояние в `AppDetailsState.Error`, в лог пишется `Log.e("AppDetailsViewModel", ...)`.
6. **Отрисовка.** `AppDetailsScreen` по состоянию выбирает ветку:
   `Loading` → `AppDetailsLoading`, `Error` → `AppDetailsError` (кнопка
   «Перезагрузить» вызывает `viewModel.getAppDetails()`), `Content` →
   `AppDetailsContent` или `ScreenshotViewer`, если открыт просмотр снимка.

Похожие приложения (`similarApps`) загружаются один раз в начале `getAppDetails()`
и не обновляются при последующих эмиссиях `Flow` карточки.

## 4. Как ViewModel получает зависимости

Пример — `AppDetailsViewModel`:

```kotlin
@HiltViewModel
class AppDetailsViewModel @Inject constructor(
    private val getAppDetailsUseCase: GetAppDetailsUseCase,
    private val getSimilarAppsUseCase: GetSimilarAppsUseCase,
) : ViewModel()
```

Ручной фабрики (`ViewModelProvider.Factory`) в проекте нет. Цепочка:

1. `@HiltAndroidApp class App` создаёт `SingletonComponent` — корневой компонент
   Hilt для приложения ([`App.kt`](../app/src/main/java/io/mmaltsev/vkeducation/App.kt)).
2. `@Module @InstallIn(SingletonComponent::class) object AppModule` предоставляет
   в этом компоненте `Retrofit`, `AppApi`, `AppDatabase`, `AppDetailsDao`,
   мапперы, `AppDetailsRepository`, `GetAppDetailsUseCase`, `SimilarAppsApi`,
   `SimilarAppMapper`, `SimilarAppsRepository`, `GetSimilarAppsUseCase`
   ([`AppModule.kt`](../app/src/main/java/io/mmaltsev/vkeducation/di/AppModule.kt)).
   Например, `provideGetAppDetailsUseCase(repository: AppDetailsRepository)`
   получает готовый `AppDetailsRepositoryImpl`, собранный из `AppApi`,
   `AppDetailsDao`, `AppDetailsMapper` и `AppDetailsEntityMapper`.
3. `MainActivity` помечена `@AndroidEntryPoint`, поэтому внутри её Compose-дерева
   доступен `hiltViewModel()`. Вызов `hiltViewModel<AppDetailsViewModel>()` в
   `AppDetailsScreen` берёт `ViewModel` из `ViewModelComponent` Activity;
   сгенерированный Hilt код создаёт `AppDetailsViewModel`, подставляя
   `GetAppDetailsUseCase` и `GetSimilarAppsUseCase` из `SingletonComponent`.
4. Для `@HiltViewModel`-класса с `@Inject constructor` Hilt генерирует
   `ViewModelComponent` и фабрику, поэтому `AppDetailsScreen` не передаёт
   зависимости вручную. (`@HiltAndroidApp class App` создаёт только
   `SingletonComponent` и к `ViewModelComponent` отношения не имеет.)
   `MainActivity` с `@AndroidEntryPoint` даёт Compose-дереву доступ к
   `hiltViewModel()`.

Итоговый граф для карточки:

```
MainActivity (@AndroidEntryPoint)
  └─ AppDetailsScreen ── hiltViewModel() ──► AppDetailsViewModel
                                              ├─ GetAppDetailsUseCase
                                              │    └─ AppDetailsRepository
                                              │         └─ AppDetailsRepositoryImpl
                                              │              ├─ AppApi ── Retrofit ── http://185.103.109.134
                                              │              ├─ AppDetailsDao ── AppDatabase (Room, "app_database")
                                              │              ├─ AppDetailsMapper (DTO → domain)
                                              │              └─ AppDetailsEntityMapper (domain ↔ entity)
                                              └─ GetSimilarAppsUseCase
                                                   └─ SimilarAppsRepository
                                                        └─ SimilarAppsRepositoryImpl
                                                             ├─ SimilarAppsApi (заглушка в памяти)
                                                             └─ SimilarAppMapper
```

## 5. Как Compose узнаёт об изменении состояния

- **Состояние экрана.** `AppDetailsViewModel` хранит приватный
  `MutableStateFlow<AppDetailsState>` (`_state`) и отдаёт наружу
  `state = _state.asStateFlow()`. `AppDetailsState` — `sealed interface` с
  `@Immutable`: `Loading`, `Error`, `Content(...)`.
  `Content` содержит `AppDetails`, список `SimilarApp`, флаг
  `descriptionCollapsed` и nullable `screenshotViewer: ScreenshotViewerState?`.
  [`AppDetailsState.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsState.kt)
- **Подписка Compose.** В `AppDetailsScreen`:
  `val state by viewModel.state.collectAsState()`. При каждом новом значении
  `StateFlow` (через `update { }` или присваивание в `getAppDetails()`) Compose
  помечает чтение `state` изменённым и перезапускает композицию
  `AppDetailsScreen`: `when (state)` выбирает другую ветку, а `AppDetailsContent`
  получает новый `Content` и перерисовывается. Дополнительных `mutableStateOf`
  для UI-состояния экрана нет.
- **Одноразовые события.** Для сообщений (сейчас `UnderDevelopment`) ViewModel
  использует `Channel<AppDetailsEvent>(BUFFERED)` и отдаёт
  `events = _events.receiveAsFlow()`
  ([`AppDetailsEvent.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsEvent.kt)).
  `ObserveEvents` в `AppDetailsScreen` собирает их в `LaunchedEffect(Unit)` и
  показывает snackbar через `SnackbarHostState`. Повторная композиция не
  повторяет показ, в отличие от состояния.
- **Просмотр снимков.** `ScreenshotViewerState(screenshotUrlList, selectedIndex)`
  — `@Immutable` data class с вычисляемыми `count`, `currentUrl`, `canGoPrevious`,
  `canGoNext` и методами `previous()`/`next()`, которые не выходят за границы
  списка; фабрика `create(list, index)` возвращает `null` для невалидного
  индекса. Просмотр — часть `AppDetailsState.Content`: `AppDetailsScreen` при
  `screenshotViewer != null` рисует поверх карточки `ScreenshotViewer`
  (чёрный фон, счётчик «N из M», кнопки «Закрыть», «Предыдущий», «Следующий»),
  а `BackHandler(enabled = isScreenshotViewerOpen)` перехватывает системный
  «Назад» и вызывает `viewModel.closeScreenshot()`. Кнопки меняют состояние
  через `viewModel.showPreviousScreenshot()` / `showNextScreenshot()`, а
  `ScreenshotsList` в карточке сообщает индекс нажатого снимка в
  `viewModel.openScreenshot(index)`.
  [`ScreenshotViewerState.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotViewerState.kt),
  [`ScreenshotViewer.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotViewer.kt),
  [`ScreenshotsList.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotsList.kt),
  [`AppDetailsScreen.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsScreen.kt)
- **Работа с изображениями.** Карточка и просмотр используют Coil 3
  (`AsyncImage`, `SubcomposeAsyncImage`). В `ScreenshotViewer` изображение
  рисуется с `ContentScale.Fit` (целиком, с сохранением пропорций), при
  загрузке показывается `CircularProgressIndicator`, при ошибке — строка
  `screenshot_viewer_error`; крестик и системный «Назад» остаются доступны.
  Все тексты — в [`strings.xml`](../app/src/main/res/values/strings.xml).

## 6. Где проверить утверждения по исходникам

- Точка входа и DI-контейнер: [`App.kt`](../app/src/main/java/io/mmaltsev/vkeducation/App.kt),
  [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml#L7-L30).
- Экран карточки и подписка на состояние: [`AppDetailsScreen.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsScreen.kt),
  [`AppDetailsViewModel.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsVIewModel.kt).
- Загрузка данных и кэширование: [`GetAppUseCase.kt`](../app/src/main/java/io/mmaltsev/vkeducation/domain/appdetails/GetAppUseCase.kt),
  [`AppDetailsRepositoryImpl.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppDetailsRepositoryImpl.kt),
  [`AppApi.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/AppApi.kt),
  [`AppDetailsDao.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/local/AppDetailsDao.kt),
  [`AppDetailsEntityMapper.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/local/AppDetailsEntityMapper.kt).
- Похожие приложения: [`SimilarAppsApi.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppsApi.kt),
  [`SimilarAppsRepositoryImpl.kt`](../app/src/main/java/io/mmaltsev/vkeducation/data/appdetails/SimilarAppsRepositoryImpl.kt).
- Связывание зависимостей: [`AppModule.kt`](../app/src/main/java/io/mmaltsev/vkeducation/di/AppModule.kt).
- Просмотр снимков: [`ScreenshotViewer.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotViewer.kt),
  [`ScreenshotViewerState.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotViewerState.kt),
  [`ScreenshotsList.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/ScreenshotsList.kt),
  [`AppDetailsContent.kt`](../app/src/main/java/io/mmaltsev/vkeducation/presentation/appdetails/AppDetailsContent.kt).
