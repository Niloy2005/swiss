package app.swiss

import android.app.Application
import android.content.Context
import app.swiss.core.backup.BackupRepository
import app.swiss.core.data.SwissDatabase
import app.swiss.core.notify.AlarmReminderScheduler
import app.swiss.core.notify.ReminderChannels
import app.swiss.core.notify.ReminderScheduler
import app.swiss.core.notify.ReminderSourceHandler
import app.swiss.core.search.GlobalSearch
import app.swiss.core.settings.Settings
import app.swiss.feature.countdowns.data.CountdownRepository
import app.swiss.feature.focus.data.FocusRepository
import app.swiss.feature.focus.data.StopwatchStore
import app.swiss.feature.habits.data.HabitRepository
import app.swiss.feature.notes.data.NotesRepository
import app.swiss.feature.qr.data.QrRepository
import app.swiss.feature.spend.data.SpendRepository
import app.swiss.feature.split.data.SplitRepository
import app.swiss.feature.subscriptions.data.SubscriptionRepository
import app.swiss.feature.tally.data.TallyRepository
import app.swiss.feature.tasks.data.TaskRepository
import app.swiss.feature.vault.data.VaultRepository
import app.swiss.feature.vibe.VibeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Clock

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: Clock = Clock.systemDefaultZone()
    val settings: Settings by lazy { Settings(appContext) }
    val database: SwissDatabase by lazy { SwissDatabase.build(appContext) }

    @Volatile
    var pendingQrPayload: String? = null

    val reminderScheduler: ReminderScheduler by lazy {
        AlarmReminderScheduler(
            context = appContext,
            clock = clock,
            handlersProvider = { reminderHandlers },
        )
    }

    val taskRepository: TaskRepository by lazy {
        TaskRepository(database.taskDao(), reminderScheduler, settings, clock)
    }
    val habitRepository: HabitRepository by lazy {
        HabitRepository(database.habitDao(), clock)
    }
    val focusRepository: FocusRepository by lazy {
        FocusRepository(appContext, database.focusDao(), reminderScheduler, clock)
    }
    val stopwatchStore: StopwatchStore by lazy {
        StopwatchStore(appContext, clock)
    }
    val countdownRepository: CountdownRepository by lazy {
        CountdownRepository(database.countdownDao())
    }
    val spendRepository: SpendRepository by lazy {
        SpendRepository(database.spendDao())
    }
    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepository(database.subscriptionDao(), spendRepository, reminderScheduler, settings, clock)
    }
    val splitRepository: SplitRepository by lazy {
        SplitRepository(database.splitDao())
    }
    val notesRepository: NotesRepository by lazy {
        NotesRepository(database.notesDao())
    }
    val qrRepository: QrRepository by lazy {
        QrRepository(database.qrDao())
    }
    val vaultRepository: VaultRepository by lazy {
        VaultRepository(database.vaultDao())
    }
    val tallyRepository: TallyRepository by lazy {
        TallyRepository(database.tallyDao(), clock)
    }
    val vibeRepository: VibeRepository by lazy {
        VibeRepository(database.moodDao(), clock)
    }

    val reminderHandlers: List<ReminderSourceHandler> by lazy {
        listOf(taskRepository, subscriptionRepository, focusRepository)
    }

    // Vault is intentionally excluded from GlobalSearch
    val globalSearch: GlobalSearch by lazy {
        GlobalSearch {
            listOf(
                taskRepository,
                notesRepository,
                spendRepository,
                subscriptionRepository,
                countdownRepository,
                splitRepository,
                habitRepository,
                qrRepository,
                tallyRepository,
                vibeRepository,
            )
        }
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(database, settings, reminderScheduler, clock)
    }
}

class SwissApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ReminderChannels.createAll(this)
        container = AppContainer(this)
        appScope.launch {
            container.reminderScheduler.rescheduleAll()
        }
    }
}
