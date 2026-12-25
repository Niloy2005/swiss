package app.swiss.feature.vault.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkCard
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.components.SwipeToDeleteRow
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.security.BiometricGate
import app.swiss.core.security.PasswordGenerator
import app.swiss.core.security.PasswordOptions
import app.swiss.core.security.SecureClipboard
import app.swiss.feature.vault.data.VaultRepository
import app.swiss.feature.vault.data.VaultSecret
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.Locale

@Composable
private fun EnforceSecureFlag() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

@Composable
fun VaultScreen(
    repository: VaultRepository,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
) {
    EnforceSecureFlag()

    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val entries by repository.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val colors = SwissTheme.colors

    var unlocked by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val canAuth = remember(context) { BiometricGate.canAuthenticate(context) }

    fun triggerAuth() {
        if (activity == null) return
        if (!canAuth) {
            authError = "Set up a device screen lock (PIN, pattern, or biometrics) to use Secure Vault."
            return
        }
        authError = null
        BiometricGate.authenticate(
            activity = activity,
            title = "Unlock Secure Vault",
            subtitle = "Verify your identity to access encrypted entries",
            onSuccess = { unlocked = true },
            onError = { msg -> authError = msg },
        )
    }

    LaunchedEffect(Unit) { triggerAuth() }

    // Auto-lock when backgrounded
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                unlocked = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    InkScaffold(
        title = "Secure Vault",
        subtitle = if (unlocked) "AES-256-GCM · Screenshots blocked" else "Locked",
        onBack = onBack,
        floatingAction = {
            if (unlocked) {
                InkButton("+ Add", onClick = onAdd, style = InkButtonStyle.FILLED)
            }
        },
    ) { innerPadding ->
        if (!unlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = SwissIcons.Vault,
                    title = "Vault is locked",
                    subtitle = authError ?: "Authenticate with biometrics or device lock to view entries.",
                    actionLabel = if (canAuth) "Unlock" else null,
                    onAction = if (canAuth) ({ triggerAuth() }) else null,
                )
            }
            return@InkScaffold
        }

        val allTags = remember(entries) {
            entries.flatMap { it.tags.split(',') }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
        }
        val filtered = remember(entries, searchQuery, selectedTag) {
            val q = searchQuery.trim().lowercase(Locale.US)
            entries.filter { e ->
                val matchesTag = selectedTag == null || e.tags.split(',').any { it.trim() == selectedTag }
                val matchesQ = q.isEmpty() ||
                    e.title.lowercase(Locale.US).contains(q) ||
                    e.username.orEmpty().lowercase(Locale.US).contains(q) ||
                    e.tags.lowercase(Locale.US).contains(q)
                matchesTag && matchesQ
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
        ) {
            InkTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search vault",
                placeholder = "Title, username, or tag",
            )
            if (allTags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        InkChip("All", selected = selectedTag == null, onClick = { selectedTag = null })
                    }
                    items(allTags) { tag ->
                        InkChip(tag, selected = selectedTag == tag, onClick = { selectedTag = tag })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyState(
                    icon = SwissIcons.Vault,
                    title = "No vault entries",
                    subtitle = "Secrets are encrypted with Android Keystore AES-256-GCM and excluded from backups.",
                    actionLabel = "Add entry",
                    onAction = onAdd,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        SwipeToDeleteRow(onDelete = { scope.launch { repository.delete(entry.id) } }) {
                            InkCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onEdit(entry.id) },
                            ) {
                                Text(entry.title, style = SwissTheme.typography.title, color = colors.ink)
                                if (!entry.username.isNullOrBlank()) {
                                    Text(entry.username, style = SwissTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                if (entry.tags.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(entry.tags.replace(",", " · "), style = SwissTheme.typography.label, color = colors.inkMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultEditScreen(
    entryId: Long?,
    repository: VaultRepository,
    clock: Clock,
    onBack: () -> Unit,
) {
    EnforceSecureFlag()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = SwissTheme.colors
    val generator = remember { PasswordGenerator() }

    var title by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var tagsText by remember { mutableStateOf("") }
    var revealPassword by remember { mutableStateOf(false) }

    var pwOpts by remember { mutableStateOf(PasswordOptions()) }

    LaunchedEffect(entryId) {
        if (entryId != null) {
            val found = repository.getById(entryId)
            if (found != null) {
                title = found.title
                username = found.username.orEmpty()
                tagsText = found.tags
                val secret = repository.decryptSecret(found).getOrDefault(VaultSecret())
                password = secret.password
                url = secret.url
                notes = secret.notes
            }
        }
    }

    InkScaffold(
        title = if (entryId == null) "New Secret" else "Edit Secret",
        subtitle = "Encrypted · 30s clipboard auto-clear",
        onBack = onBack,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                InkTextField(title, { title = it }, "Title", placeholder = "e.g. GitHub, Bank")
                InkTextField(username, { username = it }, "Username / Email", placeholder = "Optional")
                InkTextField(
                    value = if (revealPassword) password else "•".repeat(password.length),
                    onValueChange = { if (revealPassword) password = it },
                    label = "Password",
                    placeholder = if (revealPassword) "Enter or generate" else "Tap Reveal to edit",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InkButton(
                        text = if (revealPassword) "Hide" else "Reveal",
                        style = InkButtonStyle.OUTLINE,
                        onClick = { revealPassword = !revealPassword },
                        modifier = Modifier.weight(1f),
                    )
                    InkButton(
                        text = "Copy (30s)",
                        enabled = password.isNotEmpty(),
                        style = InkButtonStyle.OUTLINE,
                        onClick = {
                            SecureClipboard.copySensitive(context, "Swiss Vault", password)
                            scope.launch { snackbarHostState.showSnackbar("Copied — clears in 30s") }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                InkCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "PASSWORD GENERATOR · ${pwOpts.length} CHARS · ${generator.strength(pwOpts).label.uppercase(Locale.US)}",
                        style = SwissTheme.typography.label,
                        color = colors.inkMuted,
                    )
                    Slider(
                        value = pwOpts.length.toFloat(),
                        onValueChange = { pwOpts = pwOpts.copy(length = it.toInt()) },
                        valueRange = 8f..64f,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InkChip("A-Z", pwOpts.upper, onClick = {
                            if (pwOpts.lower || pwOpts.digits || pwOpts.symbols) pwOpts = pwOpts.copy(upper = !pwOpts.upper)
                        })
                        InkChip("a-z", pwOpts.lower, onClick = {
                            if (pwOpts.upper || pwOpts.digits || pwOpts.symbols) pwOpts = pwOpts.copy(lower = !pwOpts.lower)
                        })
                        InkChip("0-9", pwOpts.digits, onClick = {
                            if (pwOpts.upper || pwOpts.lower || pwOpts.symbols) pwOpts = pwOpts.copy(digits = !pwOpts.digits)
                        })
                        InkChip("!@#", pwOpts.symbols, onClick = {
                            if (pwOpts.upper || pwOpts.lower || pwOpts.digits) pwOpts = pwOpts.copy(symbols = !pwOpts.symbols)
                        })
                    }
                    Spacer(Modifier.height(10.dp))
                    InkButton(
                        text = "Generate password",
                        style = InkButtonStyle.OUTLINE,
                        onClick = {
                            password = generator.generate(pwOpts)
                            revealPassword = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                InkTextField(url, { url = it }, "URL (copy only)", placeholder = "Optional")
                InkTextField(notes, { notes = it }, "Notes", placeholder = "Optional", singleLine = false)
                InkTextField(tagsText, { tagsText = it }, "Tags (comma-separated)", placeholder = "work, finance")

                Hairline()
                InkButton(
                    text = "Save encrypted",
                    enabled = title.isNotBlank(),
                    onClick = {
                        scope.launch {
                            repository.save(
                                id = entryId,
                                title = title,
                                username = username,
                                secret = VaultSecret(password = password, url = url, notes = notes),
                                tags = tagsText.split(','),
                                nowMillis = clock.millis(),
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
