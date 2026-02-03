package com.example.san.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.san.SmartAudioNotesApp
import com.example.san.ui.common.HomeVmFactory
import com.example.san.ui.theme.BlackColor
import com.example.san.ui.theme.GrayColor
import com.example.san.ui.theme.OrangeColor
import com.example.san.ui.theme.WhiteColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onRecord: () -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as SmartAudioNotesApp
    val vm: HomeViewModel = viewModel(factory = HomeVmFactory(app.container))
    val state by vm.uiState.collectAsState()

    Scaffold(
        containerColor = BlackColor,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Smart Audio Notes", color = WhiteColor) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BlackColor,
                    titleContentColor = WhiteColor
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onRecord,
                containerColor = OrangeColor,
                contentColor = WhiteColor
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Dodaj")
            }
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = state.pretraga,
                onValueChange = vm::onPretragaChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Pretraga po naslovu", color = WhiteColor) },
                placeholder = { Text("Unesi naziv...", color = WhiteColor.copy(alpha = 0.7f)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Pretraga",
                        tint = WhiteColor
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GrayColor,
                    unfocusedContainerColor = GrayColor,
                    disabledContainerColor = GrayColor,

                    focusedTextColor = WhiteColor,
                    unfocusedTextColor = WhiteColor,
                    disabledTextColor = WhiteColor.copy(alpha = 0.6f),

                    focusedLabelColor = WhiteColor,
                    unfocusedLabelColor = WhiteColor.copy(alpha = 0.8f),

                    focusedPlaceholderColor = WhiteColor.copy(alpha = 0.7f),
                    unfocusedPlaceholderColor = WhiteColor.copy(alpha = 0.7f),

                    focusedLeadingIconColor = WhiteColor,
                    unfocusedLeadingIconColor = WhiteColor,

                    focusedBorderColor = WhiteColor.copy(alpha = 0.35f),
                    unfocusedBorderColor = WhiteColor.copy(alpha = 0.20f),

                    cursorColor = WhiteColor
                )
            )

            Spacer(Modifier.height(12.dp))

            if (state.notes.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Nema beleški još.", color = WhiteColor)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.notes) { n ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNote(n.note.id) },
                            colors = CardDefaults.cardColors(
                                containerColor = GrayColor,
                                contentColor = WhiteColor
                            )
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    n.note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteColor
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Tagovi: " + (if (n.tags.isEmpty()) "—" else n.tags.joinToString { it.name }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WhiteColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}