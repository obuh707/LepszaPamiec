package pl.kognitest

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

sealed interface Screen {
    data object Home : Screen
    data class Training(val settings: Settings) : Screen
    data class Result(val session: Session, val origin: Origin, val reviewIndex: Int = -1) : Screen
    data object History : Screen
    data object SettingsScreen : Screen
    data object Warmup : Screen
    data object Contest : Screen
    data object SetupLoci : Screen
    data object SetupDigits : Screen
    data object SetupPegs : Screen
    data object SetupGsp : Screen
    data object DrillGsp : Screen
    data object Reading : Screen
    data object MyListScreen : Screen
    data object Speaking : Screen
    data object Puzzles : Screen
    data object Body : Screen
    data object Stats : Screen
    data object Journal : Screen
    data object Knowledge : Screen
    data object Control : Screen
    data object Mindful : Screen
    data object SetupDays : Screen
    data class DelayedRecallScreen(val session: Session, val index: Int) : Screen
}

/** Planowanie powiadomień o powtórkach (na Androidzie WorkManager; na Windows powtórki widać na ekranie głównym). */
interface ReviewScheduler {
    fun schedule(timestamp: Long, index: Int, delayMs: Long)
    fun cancel(timestamp: Long, index: Int)

    /** Czy system pokazuje przypomnienia, gdy aplikacja jest zamknięta. */
    val hasNotifications: Boolean get() = true

    /** Codzienne przypomnienia „3 × 3 minuty” o podanych godzinach; pusta lista wyłącza. */
    fun mindfulReminders(hours: List<Int>)
}

/** Wartość „delayedTs” oznaczająca otwarcie z przypomnienia o uważności. */
const val OPEN_MINDFUL = -1L

/** Cała aplikacja – wspólna dla Androida i Windows. */
@Composable
fun App(storage: Storage, reviews: ReviewScheduler, delayedTs: Long = 0L, onDelayedConsumed: () -> Unit = {}) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var run by remember { mutableIntStateOf(0) } // nowy klucz = świeży trening

    // otwarcie z powiadomienia
    LaunchedEffect(delayedTs) {
        if (delayedTs == OPEN_MINDFUL) {
            if (screen == Screen.Home) screen = Screen.Mindful // nie przerywamy trwającego treningu
            onDelayedConsumed()
        }
        if (delayedTs > 0L) {
            storage.find(delayedTs)?.let { s ->
                val idx = s.dueReviewIndex(System.currentTimeMillis())
                if (idx >= 0) screen = Screen.DelayedRecallScreen(s, idx)
            }
            onDelayedConsumed()
        }
    }

    when (val s = screen) {
        Screen.Home -> HomeScreen(
            storage = storage,
            onStart = {
                run++
                screen = Screen.Training(it)
            },
            onHistory = { screen = Screen.History },
            onDelayed = { s, idx -> screen = Screen.DelayedRecallScreen(s, idx) },
            onSettings = { screen = Screen.SettingsScreen },
            onWarmup = { screen = Screen.Warmup },
            onContest = { screen = Screen.Contest },
            onReading = { screen = Screen.Reading },
            onMyList = { screen = Screen.MyListScreen },
            onSpeaking = { screen = Screen.Speaking },
            onPuzzles = { screen = Screen.Puzzles },
            onBody = { screen = Screen.Body },
            onStats = { screen = Screen.Stats },
            onJournal = { screen = Screen.Journal },
            onKnowledge = { screen = Screen.Knowledge },
            onControl = { screen = Screen.Control },
            onMindful = { screen = Screen.Mindful },
        )
        Screen.SettingsScreen -> SettingsScreen(
            storage = storage,
            onBack = { screen = Screen.Home },
            onEditLoci = { screen = Screen.SetupLoci },
            onEditDigits = { screen = Screen.SetupDigits },
            onEditPegs = { screen = Screen.SetupPegs },
            onEditGsp = { screen = Screen.SetupGsp },
            onDrillGsp = { screen = Screen.DrillGsp },
            onEditDays = { screen = Screen.SetupDays },
        )
        Screen.SetupGsp -> GspSetupScreen(
            storage = storage,
            onBack = { screen = Screen.SettingsScreen },
            onDrill = { screen = Screen.DrillGsp },
        )
        Screen.DrillGsp -> GspDrillScreen(storage) { screen = Screen.SettingsScreen }
        Screen.Reading -> ReadingScreen(storage) { screen = Screen.Home }
        Screen.MyListScreen -> MyListScreen(
            storage = storage,
            onFinish = { session ->
                storage.save(session)
                session.reviews.forEachIndexed { k, r ->
                    reviews.schedule(session.timestamp, k, r.dueAt - session.timestamp)
                }
                screen = Screen.Result(session, Origin.TRAINING)
            },
            onBack = { screen = Screen.Home },
        )
        Screen.SetupLoci -> LociSetupScreen(storage) { screen = Screen.SettingsScreen }
        Screen.SetupDigits -> DigitImagesSetupScreen(storage) { screen = Screen.SettingsScreen }
        Screen.SetupDays -> DayPegsSetupScreen(storage) { screen = Screen.SettingsScreen }
        Screen.SetupPegs -> HourPegsSetupScreen(storage) { screen = Screen.SettingsScreen }
        Screen.Warmup -> {
            BackHandler { screen = Screen.Home }
            WarmupScreen { screen = Screen.Home }
        }
        Screen.Contest -> ContestScreen(storage) { screen = Screen.Home }
        Screen.Speaking -> SpeakingScreen(storage) { screen = Screen.Home }
        Screen.Puzzles -> PuzzlesScreen(storage) { screen = Screen.Home }
        Screen.Body -> BodyScreen(storage) { screen = Screen.Home }
        Screen.Mindful -> MindfulScreen(storage, reviews) { screen = Screen.Home }
        Screen.Stats -> StatsScreen(storage) { screen = Screen.Home }
        Screen.Journal -> JournalScreen(storage) { screen = Screen.Home }
        Screen.Knowledge -> KnowledgeScreen(storage) { screen = Screen.Home }
        Screen.Control -> ControlTestScreen(storage) { screen = Screen.Home }
        is Screen.Training -> key(run) {
            TrainingFlow(
                settings = s.settings,
                storage = storage,
                onFinish = { session ->
                    storage.save(session)
                    session.levelAfter?.let { storage.setLevel(session.content, it) }
                    session.reviews.forEachIndexed { k, r ->
                        reviews.schedule(session.timestamp, k, r.dueAt - session.timestamp)
                    }
                    screen = Screen.Result(session, Origin.TRAINING)
                },
                onAbort = { screen = Screen.Home },
            )
        }
        is Screen.Result -> ResultScreen(
            session = s.session,
            history = remember(s) { storage.load() },
            origin = s.origin,
            reviewIndex = s.reviewIndex,
            onAgain = if (s.origin == Origin.TRAINING && s.session.content != Content.MYLIST) {
                {
                    run++
                    screen = Screen.Training(storage.settings())
                }
            } else {
                null
            },
            onBack = { screen = if (s.origin == Origin.HISTORY) Screen.History else Screen.Home },
            onChange = { updated ->
                storage.update(updated)
                screen = Screen.Result(updated, s.origin, s.reviewIndex)
            },
        )
        Screen.History -> HistoryScreen(
            storage = storage,
            onOpen = { screen = Screen.Result(it, Origin.HISTORY) },
            onBack = { screen = Screen.Home },
        )
        is Screen.DelayedRecallScreen -> key(s.session.timestamp, s.index) {
            DelayedFlow(
                session = s.session,
                index = s.index,
                settings = remember { storage.settings() },
                onFinish = { updated ->
                    storage.update(updated)
                    updated.reviews.forEachIndexed { k, r ->
                        if (!r.pending) reviews.cancel(updated.timestamp, k)
                    }
                    screen = Screen.Result(updated, Origin.DELAYED, s.index)
                },
                onAbort = { screen = Screen.Home },
            )
        }
    }
}
