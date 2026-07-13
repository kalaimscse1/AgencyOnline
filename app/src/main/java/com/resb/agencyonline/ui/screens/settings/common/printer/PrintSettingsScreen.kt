package com.resb.agencyonline.ui.screens.settings.common.printer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.resb.agencyonline.model.PrintSettings
import com.resb.agencyonline.ui.theme.PrimaryGreen
import com.resb.agencyonline.ui.theme.SurfaceLight
import com.resb.agencyonline.ui.viewModel.settings.common.printer.PrintSettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintSettingsScreen(
    onCreateNew: () -> Unit,
    onEdit: (Long) -> Unit,
    onBack: () -> Unit,
    viewModel: PrintSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var deleteCandidate by remember { mutableStateOf<PrintSettings?>(null) }

    LaunchedEffect(Unit) {
        viewModel.message.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Print Settings", color = SurfaceLight) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = SurfaceLight) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen,
                    titleContentColor = SurfaceLight,
                    navigationIconContentColor = SurfaceLight
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateNew,
                containerColor = PrimaryGreen,
                contentColor = SurfaceLight
            ) {
                Icon(Icons.Default.Add, "New Print Profile")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PrimaryGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Print Profiles", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    Text("Configure paper size, margins, header/footer, printer, and thermal settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                }
                items(uiState.profiles, key = { it.id }) { profile ->
                    PrintProfileCard(
                        profile = profile,
                        isActive = profile.id == uiState.activeProfile?.id,
                        onEdit = { onEdit(profile.id) },
                        onSetDefault = {
                            viewModel.setDefault(profile.id)
                            scope.launch { snackbarHostState.showSnackbar("Default profile updated") }
                        },
                        onDelete = { deleteCandidate = profile }
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    deleteCandidate?.let { profile ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete Profile") },
            text = { Text("Delete \"${profile.profileName}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(profile); deleteCandidate = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun PrintProfileCard(
    profile: PrintSettings,
    isActive: Boolean,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isActive) PrimaryGreen.copy(alpha = 0.1f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (profile.printerType.name.contains("THERMAL")) Icons.Default.Receipt
                    else Icons.Default.Print,
                    contentDescription = null,
                    tint = PrimaryGreen
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(profile.profileName, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall)

                    }
                    if (isActive) {
                        AssistChip(onClick = {}, label = { Text("Default",
                            style = MaterialTheme.typography.labelSmall) })
                    }
                    Text(profile.printerType.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, "Options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Default.Edit, null) },
                            onClick = { showMenu = false; onEdit() })
                        DropdownMenuItem(text = { Text("Set as Default") },
                            leadingIcon = { Icon(Icons.Default.Star, null) },
                            onClick = { showMenu = false; onSetDefault() })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("Delete",
                            color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, null,
                                tint = MaterialTheme.colorScheme.error) },
                            onClick = { showMenu = false; onDelete() })
                    }
                }
            }

            HorizontalDivider()

            // Summary row
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                InfoChip(Icons.Default.Article, "${profile.paperSize.name} · ${profile.orientation.name}")
                InfoChip(Icons.Default.SpaceBar, "M: ${profile.marginTopMm.toInt()}/${profile.marginBottomMm.toInt()}/${profile.marginLeftMm.toInt()}/${profile.marginRightMm.toInt()} mm")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                InfoChip(Icons.Default.ContentCopy, "${profile.defaultCopies} cop${if (profile.defaultCopies > 1) "ies" else "y"}")
                if (profile.printerType.name.contains("THERMAL")) {
                    InfoChip(Icons.Default.Receipt, "${profile.thermalPrinterWidthMm}mm · ${profile.thermalPrinterDpi}DPI")
                }
                if (profile.printerName.isNotBlank()) {
                    InfoChip(Icons.Default.Print, profile.printerName)
                }
            }
        }
    }
}

@Composable
fun InfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
