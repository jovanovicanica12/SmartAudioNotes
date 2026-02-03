package com.example.san.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.san.SmartAudioNotesApp
import com.example.san.audio.AudioPlayer
import com.example.san.ui.common.DetailVmFactory
import com.example.san.ui.theme.BlackColor
import com.example.san.ui.theme.GrayColor
import com.example.san.ui.theme.OrangeColor
import com.example.san.ui.theme.WhiteColor
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    noteId: Long,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as SmartAudioNotesApp
    val vm: NoteDetailViewModel = viewModel(factory = DetailVmFactory(noteId, app.container))
    val state by vm.ui.collectAsState()

    var showDelete by remember { mutableStateOf(false) }

    val player = remember { AudioPlayer() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    val isPlaying by player.isPlaying.collectAsState()
    val pos by player.positionMs.collectAsState()
    val dur by player.durationMs.collectAsState()

    LaunchedEffect(Unit) {
        while (true) {
            player.tick()
            delay(200)
        }
    }

    val note = state.data?.note

    if (showDelete) {
        AlertDialog(
            containerColor = GrayColor,
            onDismissRequest = { showDelete = false },
            title = { Text("Brisanje beleške", color = WhiteColor) },
            text = { Text("Da li si siguran/na da želiš da obrišeš ovu belešku?", color = WhiteColor) },
            confirmButton = {
                Button(
                    onClick = {
                        showDelete = false
                        player.stop()
                        vm.obrisiBelešku(onBack)
                    }
                ) { Text("Obriši", color = WhiteColor) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Otkaži", color = WhiteColor) }
            }
        )
    }

    Scaffold(
        containerColor = BlackColor,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Detalji beleške", color = WhiteColor) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.ArrowBack, null, tint = WhiteColor)
                    }
                },
                actions = {
                    IconButton(onClick = vm::toggleEdit) {
                        Icon(Icons.Outlined.Edit, null, tint = OrangeColor)
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.Delete, null, tint = OrangeColor)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BlackColor
                )
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .padding(16.dp)
        ) {

            if (note == null) {
                Text("Beleška ne postoji.", color = WhiteColor)
                return@Column
            }

            OutlinedTextField(
                value = if (state.edit) state.izmenjenNaslov else note.title,
                onValueChange = { if (state.edit) vm.onNaslovChange(it) },
                enabled = state.edit,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Naslov", color = WhiteColor) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = WhiteColor),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GrayColor,
                    unfocusedContainerColor = GrayColor,
                    disabledContainerColor = GrayColor,

                    focusedTextColor = WhiteColor,
                    unfocusedTextColor = WhiteColor,
                    disabledTextColor = WhiteColor,

                    cursorColor = WhiteColor,
                    focusedBorderColor = WhiteColor.copy(alpha = 0.3f),
                    unfocusedBorderColor = WhiteColor.copy(alpha = 0.15f),
                    disabledBorderColor = WhiteColor.copy(alpha = 0.1f)
                )
            )

            if (state.edit) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = vm::sacuvajNaslov,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangeColor,
                            contentColor = WhiteColor
                        )
                    ) {
                        Icon(Icons.Filled.Save, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Sačuvaj")
                    }
                    OutlinedButton(onClick = vm::odustani) {
                        Text("Otkaži", color = WhiteColor)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text("Tagovi", color = WhiteColor)
            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = state.noviTag,
                onValueChange = vm::onNoviTagChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Dodaj tag", color = WhiteColor) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GrayColor,
                    unfocusedContainerColor = GrayColor,
                    focusedTextColor = WhiteColor,
                    unfocusedTextColor = WhiteColor
                )
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = vm::dodajTag,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeColor,
                    contentColor = WhiteColor
                )
            ) {
                Text("Dodaj")
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.data?.tags ?: emptyList()) { tag ->
                    AssistChip(
                        onClick = {},
                        label = { Text(tag.name, color = WhiteColor) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                null,
                                tint = WhiteColor,
                                modifier = Modifier.clickable {
                                    vm.obrisiTag(tag.id)
                                }
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text("Audio snimak", color = WhiteColor)
            Spacer(Modifier.height(8.dp))

            val audioFile = remember(note.audioPath) { File(note.audioPath) }

            Button(
                onClick = {
                    if (!audioFile.exists()) return@Button
                    if (isPlaying) player.pause() else player.play(ctx, audioFile)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeColor,
                    contentColor = WhiteColor
                )
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null
                )
                Spacer(Modifier.width(10.dp))
                Text(if (isPlaying) "Pauza" else "Pusti")
            }

            Spacer(Modifier.height(12.dp))
            ProgressWave(
                progress = if (dur > 0) pos.toFloat() / dur else 0f,
                color = OrangeColor
            )

            Spacer(Modifier.height(20.dp))

            Text("Transkript", color = WhiteColor)
            Spacer(Modifier.height(8.dp))

            Card(colors = CardDefaults.cardColors(containerColor = GrayColor)) {
                Text(
                    text = note.transcript ?: "Još nema transkripta.",
                    color = WhiteColor,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = vm::transkribuj,
                enabled = !state.transkribuje,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeColor,
                    contentColor = WhiteColor
                )
            ) {
                Text(if (state.transkribuje) "Transkribujem..." else "Transkribuj")
            }

            state.greska?.let {
                Spacer(Modifier.height(8.dp))
                Text("Greška: $it", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun ProgressWave(progress: Float, color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val bars = 60
        val gap = size.width / (bars * 2f)
        val barWidth = gap
        val centerY = size.height / 2f

        repeat(bars) { i ->
            val amp = 0.25f + (i % 7) * 0.08f
            val barHeight = size.height * amp
            val x = i * (barWidth + gap) + gap

            drawLine(
                color = color,
                start = Offset(x, centerY - barHeight / 2),
                end = Offset(x, centerY + barHeight / 2),
                strokeWidth = if (i / bars.toFloat() <= progress) 6f else 3f
            )
        }
    }
}