package dev.pythonbook.pocket.ui.playground

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pythonbook.pocket.R
import dev.pythonbook.pocket.playground.PlaygroundSession
import dev.pythonbook.pocket.playground.TerminalLine

private val CodeStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp)

/**
 * Playground: an editor above a terminal, split by a draggable divider.
 *
 * The editor is deliberately small. It lists the files of the current project,
 * lets the reader type, saves on demand and runs the project; there is no
 * completion, no language server and no tabs. Everything else is the terminal
 * below it, which is the same session described in `docs/playground.md`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaygroundScreen(
    session: PlaygroundSession,
    onBack: () -> Unit,
    onOpenProjects: () -> Unit,
) {
    val state by session.state.collectAsStateWithLifecycle()
    var showPicker by rememberSaveable { mutableStateOf(false) }

    // Fraction of the body given to the editor. Persisted across rotation so a
    // reader who prefers a big terminal keeps it.
    var editorFraction by rememberSaveable { mutableFloatStateOf(0.48f) }
    var editorFocused by remember { mutableStateOf(false) }
    var terminalFocused by remember { mutableStateOf(false) }

    // While typing, the pane being typed in wins: the keyboard already takes a
    // third of the screen, and splitting the rest evenly left both panes useless.
    // The floor matters — shrinking the editor to a sliver made it untappable,
    // so there was no way back except dragging the handle.
    val effectiveFraction = when {
        editorFocused -> 0.62f
        terminalFocused -> 0.34f
        else -> editorFraction
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.playground_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = state.displayPath,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.playground_back))
                    }
                },
                actions = {
                    // Reachable even with no file open: the editor header's own
                    // button only exists once something is being edited.
                    TextButton(onClick = { showPicker = true }) {
                        Text(stringResource(R.string.editor_files))
                    }
                    TextButton(onClick = onOpenProjects) {
                        Text(stringResource(R.string.playground_projects))
                    }
                    if (state.running) {
                        TextButton(onClick = { session.cancel() }) {
                            Text(stringResource(R.string.playground_cancel))
                        }
                    }
                },
            )
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            val bodyPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)

            Column(Modifier.fillMaxSize()) {
                if (state.editorFile != null) {
                    EditorPane(
                        state = state,
                        onTextChange = session::updateEditorText,
                        onOpenPicker = { showPicker = true },
                        onSave = { session.saveEditor() },
                        onClose = { session.closeEditor() },
                        onRun = { session.runEditor() },
                        onFocusChange = { editorFocused = it },
                        modifier = Modifier.weight(effectiveFraction),
                    )

                    SplitHandle(
                        onDrag = { delta ->
                            editorFraction = (editorFraction + delta / bodyPx)
                                .coerceIn(0.22f, 0.82f)
                        },
                    )

                    TerminalPane(
                        session = session,
                        state = state,
                        onFocusChange = { terminalFocused = it },
                        modifier = Modifier.weight(1f - effectiveFraction),
                    )
                } else {
                    TerminalPane(
                        session = session,
                        state = state,
                        onFocusChange = { terminalFocused = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showPicker) {
        FilePickerSheet(
            entries = remember(state.cwd, showPicker) { session.filesForPicker() },
            onDismiss = { showPicker = false },
            onPick = { entry ->
                session.openEntry(entry)
                showPicker = false
            },
        )
    }
}

// ---------------------------------------------------------------------- editor

@Composable
private fun EditorPane(
    state: PlaygroundSession.UiState,
    onTextChange: (String) -> Unit,
    onOpenPicker: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    onRun: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.editorTitle,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            // A single dot is quieter than a "modified" label in a pane this
            // small, and the notice is transient feedback for save failures.
            val notice = state.editorNotice
            when {
                notice != null -> Text(
                    text = notice,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (notice == "Saved") {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                state.editorDirty -> Text(
                    text = "•",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            TextButton(onClick = onSave, enabled = state.editorDirty) {
                Text(stringResource(R.string.editor_save))
            }
            TextButton(onClick = onRun) {
                Text(stringResource(R.string.editor_run))
            }
            TextButton(onClick = onOpenPicker) {
                Text(stringResource(R.string.editor_files))
            }
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.editor_close))
            }
        }

        HorizontalDivider()

        EditorBody(
            text = state.editorText,
            onTextChange = onTextChange,
            onFocusChange = onFocusChange,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun EditorBody(
    text: String,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val lines = remember(text) { text.count { it == '\n' } + 1 }
    val gutterWidth = remember(lines) {
        // Right-align the numbers; three digits covers almost every example.
        (lines.toString().length.coerceAtLeast(1) * 9 + 10).dp
    }

    Row(
        modifier = modifier
            .verticalScroll(scroll)
            .padding(vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .width(gutterWidth)
                .padding(end = 6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            repeat(lines) { index ->
                Text(
                    text = "${index + 1}",
                    style = CodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
                .onFocusChanged { onFocusChange(it.isFocused) },
            textStyle = CodeStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        )
    }
}

// -------------------------------------------------------------------- terminal

@Composable
private fun TerminalPane(
    session: PlaygroundSession,
    state: PlaygroundSession.UiState,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    var input by rememberSaveable { mutableStateOf("") }
    val promptFocus = remember { FocusRequester() }

    // When a program starts waiting for stdin, put the cursor in the field so
    // the reader can answer without hunting for it.
    LaunchedEffect(state.acceptsStdin) {
        if (state.acceptsStdin) {
            runCatching { promptFocus.requestFocus() }
        }
    }

    LaunchedEffect(state.lines.size) {
        if (state.lines.isNotEmpty()) {
            listState.animateScrollToItem(state.lines.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!session.isToolchainReady) {
            Text(
                text = stringResource(R.string.playground_no_toolchain),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            items(state.lines) { line -> OutputLine(line) }
        }

        HorizontalDivider()

        // One field for both command entry and stdin: swapping fields lost
        // focus mid-command and a stray Enter landed on the top bar.
        PromptRow(
            prompt = if (state.acceptsStdin) "stdin" else state.prompt,
            enabled = !state.running || state.acceptsStdin,
            hint = when {
                state.acceptsStdin -> stringResource(R.string.playground_stdin)
                state.running -> "running…"
                else -> "help"
            },
            sendLabel = state.acceptsStdin,
            focusRequester = promptFocus,
            onUp = {
                if (!state.acceptsStdin) session.historyUp()?.let { input = it }
            },
            onDown = {
                if (!state.acceptsStdin) session.historyDown()?.let { input = it }
            },
            value = input,
            onValueChange = { input = it },
            onFocusChange = onFocusChange,
            onSubmit = {
                val line = input
                input = ""
                if (state.acceptsStdin) session.sendStdin(line) else session.submit(line)
            },
        )
    }
}

@Composable
private fun PromptRow(
    prompt: String,
    enabled: Boolean,
    hint: String,
    sendLabel: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    focusRequester: FocusRequester? = null,
    onFocusChange: (Boolean) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(Modifier.weight(1f).padding(start = 8.dp)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    imeAction = if (sendLabel) ImeAction.Send else ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onSend = { onSubmit() },
                    onDone = { onSubmit() },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (focusRequester != null) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        },
                    )
                    .onFocusChanged { onFocusChange(it.isFocused) },
            )
            if (value.isEmpty()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }

        if (!sendLabel) {
            TextButton(onClick = onUp, enabled = enabled) { Text("↑") }
            TextButton(onClick = onDown, enabled = enabled) { Text("↓") }
        }
        TextButton(onClick = onSubmit, enabled = enabled) {
            Text(stringResource(if (sendLabel) R.string.playground_send else R.string.playground_run))
        }
    }
}

@Composable
private fun OutputLine(line: TerminalLine) {
    val color = when (line.kind) {
        TerminalLine.Kind.ERROR -> MaterialTheme.colorScheme.error
        TerminalLine.Kind.INPUT -> MaterialTheme.colorScheme.primary
        TerminalLine.Kind.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
        TerminalLine.Kind.OUTPUT -> MaterialTheme.colorScheme.onSurface
    }

    Text(
        text = line.text,
        style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = color),
    )
}

// ---------------------------------------------------------------------- pieces

/** Draggable divider: 16 dp of touch target around a 2 dp visible bar. */
@Composable
private fun SplitHandle(onDrag: (Float) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .draggable(
                state = rememberDraggableState { delta -> onDrag(delta) },
                orientation = Orientation.Vertical,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(3.dp)
                .background(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(2.dp),
                ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilePickerSheet(
    entries: List<PlaygroundSession.FileEntry>,
    onDismiss: () -> Unit,
    onPick: (PlaygroundSession.FileEntry) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.editor_files),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )

            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.editor_no_files),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }

            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(entries) { entry ->
                    TextButton(
                        onClick = { onPick(entry) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = entry.label,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
