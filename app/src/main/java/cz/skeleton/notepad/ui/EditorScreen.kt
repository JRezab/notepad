package cz.skeleton.notepad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import cz.skeleton.notepad.NotepadApp
import cz.skeleton.notepad.data.NotesRepository
import cz.skeleton.notepad.security.PrivateSession
import cz.skeleton.notepad.ui.theme.NothingBlack
import cz.skeleton.notepad.ui.theme.NothingCardHigh
import cz.skeleton.notepad.ui.theme.NothingGray
import cz.skeleton.notepad.ui.theme.NothingGrayDim
import cz.skeleton.notepad.ui.theme.NothingRed

@Composable
fun EditorScreen(nav: NavController, noteId: Long, isPrivate: Boolean) {
    val context = LocalContext.current
    val app = context.applicationContext as NotepadApp
    val repo: NotesRepository = if (isPrivate) app.privateNotesRepository else app.notesRepository
    val vm: EditorViewModel = viewModel(
        key = "edit-$isPrivate-$noteId",
        factory = VMFactory { EditorViewModel(repo, noteId) },
    )
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (isPrivate) {
        SecureScreen()
        LaunchedEffect(PrivateSession.dek) {
            if (!PrivateSession.unlocked) nav.popBackStack("home", inclusive = false)
        }
    }

    val close = { vm.close { nav.popBackStack() } }
    BackHandler { close() }

    Scaffold(containerColor = NothingBlack) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = close) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Zpět",
                        tint = Color.White,
                    )
                }
                if (isPrivate) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "● SOUKROMÁ",
                        color = NothingRed,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        letterSpacing = 3.sp,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = vm::togglePin) {
                    Icon(
                        if (vm.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (vm.pinned) "Odepnout" else "Připnout",
                        tint = if (vm.pinned) NothingRed else NothingGray,
                    )
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = "Smazat",
                        tint = NothingGray,
                    )
                }
            }

            BasicTextField(
                value = vm.title,
                onValueChange = vm::onTitleChange,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                cursorBrush = SolidColor(NothingRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                decorationBox = { inner ->
                    Box {
                        if (vm.title.isEmpty()) {
                            Text(
                                "Název",
                                color = NothingGrayDim,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        inner()
                    }
                },
            )

            BasicTextField(
                value = vm.content,
                onValueChange = vm::onContentChange,
                textStyle = TextStyle(
                    color = Color(0xFFE6E6E6),
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                ),
                cursorBrush = SolidColor(NothingRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                decorationBox = { inner ->
                    Box {
                        if (vm.content.isEmpty()) {
                            Text("Piš…", color = NothingGrayDim, fontSize = 16.sp)
                        }
                        inner()
                    }
                },
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = NothingCardHigh,
            title = { Text("Smazat poznámku?", color = Color.White) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    vm.deleteAndClose { nav.popBackStack() }
                }) { Text("Smazat", color = NothingRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Zrušit", color = NothingGray)
                }
            },
        )
    }
}
