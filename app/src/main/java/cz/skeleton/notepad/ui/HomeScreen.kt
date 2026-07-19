package cz.skeleton.notepad.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import cz.skeleton.notepad.NotepadApp
import cz.skeleton.notepad.data.NoteUi
import cz.skeleton.notepad.data.NotesRepository
import cz.skeleton.notepad.security.BiometricGate
import cz.skeleton.notepad.security.CryptoManager
import cz.skeleton.notepad.security.PrivateSession
import cz.skeleton.notepad.security.UnlockResult
import cz.skeleton.notepad.security.findActivity
import cz.skeleton.notepad.ui.theme.NothingBlack
import cz.skeleton.notepad.ui.theme.NothingCard
import cz.skeleton.notepad.ui.theme.NothingCardHigh
import cz.skeleton.notepad.ui.theme.NothingGray
import cz.skeleton.notepad.ui.theme.NothingGrayDim
import cz.skeleton.notepad.ui.theme.NothingRed
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun HomeScreen(nav: NavController, isPrivate: Boolean) {
    val context = LocalContext.current
    val app = context.applicationContext as NotepadApp
    val repo: NotesRepository = if (isPrivate) app.privateNotesRepository else app.notesRepository
    val vm: NoteListViewModel = viewModel(
        key = if (isPrivate) "list-private" else "list-public",
        factory = VMFactory { NoteListViewModel(repo) },
    )
    val notes by vm.notes.collectAsState()
    val query by vm.query.collectAsState()
    val scope = rememberCoroutineScope()
    var showResetDialog by remember { mutableStateOf(false) }

    if (isPrivate) {
        SecureScreen()
        // Zamčení session (pozadí aplikace) vrací zpět na veřejný přehled.
        LaunchedEffect(PrivateSession.dek) {
            if (!PrivateSession.unlocked) nav.popBackStack("home", inclusive = false)
        }
        BackHandler {
            nav.popBackStack()
            PrivateSession.clear()
        }
    }

    val density = LocalDensity.current
    val thresholdPx = with(density) { 110.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }

    val onPullTriggered by rememberUpdatedState {
        val activity = context.findActivity()
        if (activity != null) {
            if (!BiometricGate.canAuthenticate(context)) {
                Toast.makeText(
                    context,
                    "Na zařízení není nastavená biometrie (otisk/obličej)",
                    Toast.LENGTH_LONG,
                ).show()
            } else {
                BiometricGate.unlock(activity) { result ->
                    when (result) {
                        is UnlockResult.Success -> {
                            PrivateSession.unlock(result.dek)
                            nav.navigate("private")
                        }
                        UnlockResult.KeyInvalidated -> showResetDialog = true
                        is UnlockResult.Error ->
                            Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                        UnlockResult.Cancelled -> Unit
                    }
                }
            }
        }
    }

    // Přetažení seznamu dolů (za horní okraj) odemyká soukromou sekci.
    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isPrivate && pull > 0f && available.y < 0f) {
                    val delta = max(available.y, -pull)
                    pull += delta
                    return Offset(0f, delta)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!isPrivate && source == NestedScrollSource.UserInput && available.y > 0f) {
                    pull = (pull + available.y * 0.55f).coerceAtMost(thresholdPx * 1.6f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val triggered = pull >= thresholdPx
                pull = 0f
                if (triggered) {
                    onPullTriggered()
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Scaffold(
        containerColor = NothingBlack,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { nav.navigate("edit?private=$isPrivate") },
                shape = CircleShape,
                containerColor = if (isPrivate) Color.White else NothingRed,
                contentColor = if (isPrivate) Color.Black else Color.White,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nová poznámka")
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(nestedScroll),
        ) {
            if (!isPrivate && pull > 0f) {
                val pullDp = with(density) { pull.toDp() }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(pullDp),
                    contentAlignment = Alignment.Center,
                ) {
                    val armed = pull >= thresholdPx
                    Text(
                        text = if (armed) "● SOUKROMÉ POZNÁMKY" else "● ● ●",
                        color = if (armed) NothingRed else NothingGrayDim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        letterSpacing = 3.sp,
                        modifier = Modifier.alpha((pull / thresholdPx).coerceIn(0.2f, 1f)),
                    )
                }
            }

            Header(isPrivate)
            SearchField(value = query, onChange = vm::onQueryChange)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            ) {
                if (notes.isEmpty()) {
                    item {
                        Box(
                            Modifier.fillParentMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = when {
                                    query.isNotBlank() -> "Nic nenalezeno"
                                    isPrivate -> "Zatím žádné soukromé poznámky"
                                    else -> "Zatím žádné poznámky\n\n(přetažením dolů otevřeš soukromé)"
                                },
                                color = NothingGrayDim,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                } else {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(
                            note = note,
                            isPrivate = isPrivate,
                            onClick = { nav.navigate("edit?id=${note.id}&private=$isPrivate") },
                            onTogglePin = { vm.togglePin(note) },
                            onDelete = { vm.delete(note) },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = NothingCardHigh,
            title = { Text("Biometrie se změnila", color = Color.White) },
            text = {
                Text(
                    "Systém zneplatnil šifrovací klíč, protože se na zařízení změnila " +
                        "biometrie. Soukromé poznámky už nelze dešifrovat.\n\n" +
                        "Chceš soukromý prostor smazat a založit znovu?",
                    color = NothingGray,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        app.privateNotesRepository.clearAll()
                        CryptoManager.resetPrivateStorage(context)
                        showResetDialog = false
                    }
                }) { Text("Smazat a obnovit", color = NothingRed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Zrušit", color = NothingGray)
                }
            },
        )
    }
}

@Composable
private fun Header(isPrivate: Boolean) {
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(if (isPrivate) NothingRed else Color.White, CircleShape),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (isPrivate) "SOUKROMÉ" else "POZNÁMKY",
                color = if (isPrivate) NothingRed else Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
            )
        }
        if (isPrivate) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = NothingRed.copy(alpha = 0.5f), thickness = 1.dp)
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        cursorBrush = SolidColor(NothingRed),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(NothingCard)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = NothingGrayDim,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text("Hledat…", color = NothingGrayDim, fontSize = 15.sp)
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Vymazat hledání",
                        tint = NothingGray,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onChange("") },
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: NoteUi,
    isPrivate: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = NothingCard,
            border = if (isPrivate) BorderStroke(1.dp, NothingRed.copy(alpha = 0.35f)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .combinedClickable(onClick = onClick, onLongClick = { menuOpen = true }),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (note.pinned) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .background(NothingRed, CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = note.title.ifBlank { "Bez názvu" },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (note.content.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = note.content,
                        color = NothingGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = formatDate(note.updatedAt),
                    color = NothingGrayDim,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (note.pinned) "Odepnout" else "Připnout", color = Color.White) },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = { Text("Smazat", color = NothingRed) },
                onClick = {
                    menuOpen = false
                    onDelete()
                },
            )
        }
    }
}
