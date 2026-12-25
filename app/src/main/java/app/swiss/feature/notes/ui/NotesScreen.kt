package app.swiss.feature.notes.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.Hairline
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.components.InkChip
import app.swiss.core.designsystem.components.InkIconButton
import app.swiss.core.designsystem.components.InkScaffold
import app.swiss.core.designsystem.components.InkTextField
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.link.TaskSink
import app.swiss.feature.notes.data.ChecklistItemEntity
import app.swiss.feature.notes.data.NoteEntity
import app.swiss.feature.notes.data.NoteTint
import app.swiss.feature.notes.data.NoteType
import app.swiss.feature.notes.data.NotesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Clock

@Composable
private fun resolveTintColor(tint: NoteTint): Color {
    val surface = SwissTheme.colors.surface
    val overlay = when (tint) {
        NoteTint.NONE -> return surface
        NoteTint.SAND -> Color(0xFF9C7A3C)
        NoteTint.SAGE -> Color(0xFF4E7A5B)
        NoteTint.SKY -> Color(0xFF4A6E8A)
        NoteTint.ROSE -> Color(0xFF8C5863)
    }
    return overlay.copy(alpha = 0.07f).compositeOver(surface)
}

@Composable
fun NotesScreen(
    repository: NotesRepository,
    onAddNote: (Boolean) -> Unit,
    onEdit: (Long, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val notes by repository.observeAllNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val allItems by repository.observeAllChecklistItems().collectAsStateWithLifecycle(initialValue = emptyList())
    val itemsByNote = remember(allItems) { allItems.groupBy { it.noteId } }

    InkScaffold(
        title = "Notes",
        onBack = onBack,
        floatingAction = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InkButton("+ List", onClick = { onAddNote(true) }, style = InkButtonStyle.OUTLINE)
                InkButton("+ Note", onClick = { onAddNote(false) }, style = InkButtonStyle.FILLED)
            }
        },
    ) { innerPadding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    icon = SwissIcons.Notes,
                    title = "No notes yet",
                    subtitle = "Capture quick notes and checklists with autosave.",
                    actionLabel = "New note",
                    onAction = { onAddNote(false) },
                )
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
            ) {
                items(notes, key = { it.id }) { note ->
                    val type = NoteType.fromCode(note.typeCode)
                    val tint = NoteTint.fromCode(note.tintCode)
                    val bg = resolveTintColor(tint)
                    val colors = SwissTheme.colors
                    val listItems = itemsByNote[note.id].orEmpty()

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEdit(note.id, type == NoteType.CHECKLIST) },
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(1.dp, colors.hairline),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (note.pinned) {
                                Text("PINNED", style = SwissTheme.typography.label, color = colors.inkMuted)
                                Spacer(Modifier.height(4.dp))
                            }
                            if (note.title.isNotBlank()) {
                                Text(
                                    text = note.title,
                                    style = SwissTheme.typography.title,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            if (type == NoteType.CHECKLIST) {
                                val doneCount = listItems.count { it.checked }
                                Text(
                                    text = "$doneCount/${listItems.size} checked",
                                    style = SwissTheme.typography.numeral,
                                    color = colors.inkMuted,
                                )
                                listItems.take(3).forEach { item ->
                                    Text(
                                        text = "${if (item.checked) "✓" else "○"} ${item.text}",
                                        style = SwissTheme.typography.bodySmall,
                                        color = colors.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                Text(
                                    text = note.body.ifBlank { "Empty note" },
                                    style = SwissTheme.typography.bodySmall,
                                    color = colors.inkMuted,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditScreen(
    noteId: Long?,
    initialChecklist: Boolean,
    repository: NotesRepository,
    taskSink: TaskSink,
    clock: Clock,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = SwissTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var activeId by remember { mutableStateOf(noteId ?: 0L) }
    var loaded by remember { mutableStateOf(noteId == null) }
    var createdAt by remember { mutableStateOf(clock.millis()) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(if (initialChecklist) NoteType.CHECKLIST else NoteType.NOTE) }
    var tint by remember { mutableStateOf(NoteTint.NONE) }
    var pinned by remember { mutableStateOf(false) }
    var items by remember { mutableStateOf<List<ChecklistItemEntity>>(emptyList()) }
    var newItemText by remember { mutableStateOf("") }
    var deleted by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId != null) {
            val found = repository.getNoteById(noteId)
            if (found != null) {
                activeId = found.id
                createdAt = found.createdAt
                title = found.title
                body = found.body
                type = NoteType.fromCode(found.typeCode)
                tint = NoteTint.fromCode(found.tintCode)
                pinned = found.pinned
                items = repository.getChecklistItems(found.id)
            }
            loaded = true
        }
    }

    // Debounced 400ms autosave
    LaunchedEffect(loaded, title, body, type, tint, pinned, items, deleted) {
        if (!loaded || deleted) return@LaunchedEffect
        val isEmpty = title.isBlank() && body.isBlank() && items.isEmpty()
        if (isEmpty && activeId == 0L) return@LaunchedEffect
        delay(400L)
        val now = clock.millis()
        val savedId = repository.saveNote(
            NoteEntity(
                id = activeId,
                title = title,
                body = body,
                typeCode = type.code,
                tintCode = tint.code,
                pinned = pinned,
                createdAt = createdAt,
                updatedAt = now,
            ),
            checklistItems = if (type == NoteType.CHECKLIST) items else emptyList(),
        )
        activeId = savedId
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!deleted && activeId != 0L && title.isBlank() && body.isBlank() && items.isEmpty()) {
                scope.launch { repository.delete(activeId) }
            }
        }
    }

    InkScaffold(
        title = if (type == NoteType.CHECKLIST) "Checklist" else "Note",
        onBack = onBack,
        actions = {
            InkIconButton(
                icon = SwissIcons.Pin,
                contentDescription = if (pinned) "Unpin" else "Pin",
                onClick = { pinned = !pinned },
            )
        },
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
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                InkTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    placeholder = "Title",
                )

                if (type == NoteType.NOTE) {
                    InkTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = "Content",
                        placeholder = "Start writing…",
                        singleLine = false,
                    )
                } else {
                    items.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { checked ->
                                    items = items.toMutableList().also {
                                        it[idx] = item.copy(checked = checked)
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = colors.inverseBg,
                                    checkmarkColor = colors.inverseInk,
                                    uncheckedColor = colors.inkMuted,
                                ),
                            )
                            Text(
                                text = item.text,
                                style = SwissTheme.typography.body.copy(
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (item.checked) colors.inkMuted else colors.ink,
                                modifier = Modifier.weight(1f),
                            )
                            InkIconButton(
                                icon = SwissIcons.Close,
                                contentDescription = "Remove item",
                                onClick = { items = items.filterIndexed { i, _ -> i != idx } },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        InkTextField(
                            value = newItemText,
                            onValueChange = { newItemText = it },
                            label = "Add item",
                            placeholder = "New checklist item",
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        InkButton(
                            text = "Add",
                            enabled = newItemText.isNotBlank(),
                            onClick = {
                                items = items + ChecklistItemEntity(
                                    noteId = activeId,
                                    text = newItemText.trim(),
                                    checked = false,
                                    sortOrder = items.size,
                                )
                                newItemText = ""
                            },
                            style = InkButtonStyle.OUTLINE,
                        )
                    }
                    if (items.any { it.checked }) {
                        InkButton(
                            text = "Move checked to bottom",
                            style = InkButtonStyle.TEXT,
                            onClick = { items = items.sortedBy { it.checked } },
                        )
                    }
                }

                Hairline()

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PAPER TINT", style = SwissTheme.typography.label, color = colors.inkMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NoteTint.entries) { t ->
                            InkChip(t.label, selected = tint == t, onClick = { tint = t })
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InkButton(
                        text = if (type == NoteType.NOTE) "To Checklist" else "To Note",
                        style = InkButtonStyle.OUTLINE,
                        onClick = {
                            if (type == NoteType.NOTE) {
                                items = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                    .mapIndexed { i, line -> ChecklistItemEntity(noteId = activeId, text = line, checked = false, sortOrder = i) }
                                type = NoteType.CHECKLIST
                            } else {
                                body = items.joinToString("\n") { it.text }
                                type = NoteType.NOTE
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    InkButton(
                        text = "Send to Tasks",
                        style = InkButtonStyle.OUTLINE,
                        onClick = {
                            scope.launch {
                                val taskTitle = title.ifBlank {
                                    if (type == NoteType.CHECKLIST) items.firstOrNull()?.text.orEmpty()
                                    else body.lineSequence().firstOrNull().orEmpty()
                                }.ifBlank { "Note task" }
                                val taskNotes = if (type == NoteType.CHECKLIST) {
                                    items.filter { !it.checked }.joinToString("\n") { "- ${it.text}" }
                                } else {
                                    body
                                }
                                taskSink.createTask(taskTitle, taskNotes.takeIf { it.isNotBlank() }, null)
                                snackbarHostState.showSnackbar("Added to Tasks")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InkButton(
                        text = "Copy",
                        style = InkButtonStyle.TEXT,
                        onClick = {
                            val full = buildShareText(title, body, type, items)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Note", full))
                            scope.launch { snackbarHostState.showSnackbar("Copied") }
                        },
                    )
                    InkButton(
                        text = "Share",
                        style = InkButtonStyle.TEXT,
                        onClick = {
                            val full = buildShareText(title, body, type, items)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                this.type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, full)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share note"))
                        },
                    )
                    if (activeId != 0L) {
                        InkButton(
                            text = "Duplicate",
                            style = InkButtonStyle.TEXT,
                            onClick = {
                                scope.launch {
                                    repository.duplicate(activeId, clock.millis())
                                    snackbarHostState.showSnackbar("Duplicated")
                                }
                            },
                        )
                        InkButton(
                            text = "Delete",
                            style = InkButtonStyle.TEXT,
                            onClick = {
                                deleted = true
                                scope.launch {
                                    repository.delete(activeId)
                                    onBack()
                                }
                            },
                        )
                    }
                }
            }
            SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

private fun buildShareText(
    title: String,
    body: String,
    type: NoteType,
    items: List<ChecklistItemEntity>,
): String = buildString {
    if (title.isNotBlank()) appendLine(title)
    if (type == NoteType.CHECKLIST) {
        items.forEach { appendLine("${if (it.checked) "[x]" else "[ ]"} ${it.text}") }
    } else if (body.isNotBlank()) {
        append(body)
    }
}.trim()
