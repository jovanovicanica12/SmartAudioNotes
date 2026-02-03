package com.example.san.ui.record

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.san.ui.theme.BlackColor
import com.example.san.ui.theme.GrayColor
import com.example.san.ui.theme.OrangeColor
import com.example.san.ui.theme.WhiteColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    vm: RecordViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    val context = LocalContext.current
    val state by vm.ui.collectAsState()

    var pendingStartRecording by remember { mutableStateOf(false) }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingStartRecording) {
                pendingStartRecording = false
                vm.startRecording()
            }
        } else {
            pendingStartRecording = false
            vm.setError("Nije dozvoljen mikrofon. Uključi dozvolu u podešavanjima aplikacije.")
        }
    }

    Scaffold(
        containerColor = BlackColor,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Snimanje",
                        color = WhiteColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Nazad",
                            tint = WhiteColor
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BlackColor,
                    titleContentColor = WhiteColor,
                    navigationIconContentColor = WhiteColor
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            OutlinedTextField(
                value = state.title,
                onValueChange = vm::onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Naslov beleške", color = WhiteColor) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GrayColor,
                    unfocusedContainerColor = GrayColor,
                    focusedTextColor = WhiteColor,
                    unfocusedTextColor = WhiteColor,
                    focusedLabelColor = WhiteColor,
                    unfocusedLabelColor = WhiteColor.copy(alpha = 0.8f),
                    cursorColor = WhiteColor,
                    focusedBorderColor = WhiteColor.copy(alpha = 0.25f),
                    unfocusedBorderColor = WhiteColor.copy(alpha = 0.15f)
                )
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = GrayColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = WhiteColor
                    )

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (state.isRecording) "Snimanje u toku..." else "Spremno za snimanje",
                            color = WhiteColor
                        )
                        Text(
                            text = if (state.isRecording) "Govori – sve se snima kao audio." else "Klikni dugme da započneš.",
                            color = WhiteColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            val btnText = when {
                state.saving -> "Čuvam..."
                state.isRecording -> "Zaustavi i sačuvaj"
                else -> "Započni snimanje"
            }

            val btnIcon = when {
                state.saving -> Icons.Outlined.Save
                state.isRecording -> Icons.Outlined.Save
                else -> Icons.Outlined.Mic
            }

            Button(
                onClick = {
                    if (state.saving) return@Button

                    if (!state.isRecording) {
                        if (hasAudioPermission()) {
                            vm.startRecording()
                        } else {
                            pendingStartRecording = true
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    } else {
                        vm.stopIUpisiBelesku { createdId ->
                            onSaved(createdId)
                        }
                    }
                },
                enabled = !state.saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrangeColor,
                    contentColor = WhiteColor
                )
            ) {
                Icon(btnIcon, contentDescription = null, tint = WhiteColor)
                Spacer(Modifier.width(10.dp))
                Text(btnText, color = WhiteColor)
            }

            if (!state.error.isNullOrBlank()) {
                Text(
                    text = "Greška: ${state.error}",
                    color = androidx.compose.material3.MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = "Napomena: Audio se snima u .wav format.",
                color = WhiteColor.copy(alpha = 0.7f)
            )
        }
    }
}