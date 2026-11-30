package com.example.smartpet.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.smartpet.FeederUiState
import com.example.smartpet.FeederViewModel
import com.example.smartpet.ui.icons.SmartPetIcons
import com.example.smartpet.ui.screens.HomeScreen
import com.example.smartpet.ui.screens.RoutinesScreen
import com.example.smartpet.ui.theme.LocalSmartPetColors
import com.example.smartpet.ui.theme.TabularNumberStyle

private enum class SmartPetTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Inicio", SmartPetIcons.Paw),
    ROUTINES("Rutinas", SmartPetIcons.Clock)
}

@Composable
fun SmartPetApp(
    viewModel: FeederViewModel,
    onRequestBluetoothConnect: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(SmartPetTab.HOME) }
    var showBtDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message,
            duration = SnackbarDuration.Short
        )
        viewModel.clearSnackbar()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SmartPetTopBar(
                state = state,
                onBluetoothPillClick = {
                    if (state.isConnected && !state.isAuthenticated) {
                        viewModel.openAuthDialog()
                    } else if (state.isConnected || state.isConnecting) {
                        showBtDialog = true
                    } else {
                        onRequestBluetoothConnect()
                    }
                },
                onQuickSyncClock = { viewModel.syncClockWithPhone() }
            )
        },
        bottomBar = {
            SmartPetBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                SmartPetTab.HOME -> HomeScreen(
                    state = state,
                    onDispenseNow = { viewModel.dispenseNow() },
                    onRequestConnect = onRequestBluetoothConnect,
                    onSelectDogSize = { viewModel.selectDogSize(it) },
                    onUpdateWeightLimitGrams = { viewModel.updateWeightLimitGrams(it) },
                    onOpenRoutinesTab = { selectedTab = SmartPetTab.ROUTINES }
                )

                SmartPetTab.ROUTINES -> RoutinesScreen(
                    state = state,
                    onApplyRoutine = { viewModel.applyRoutine(it) },
                    onSaveCustomRoutine = { id, name, schedules, applyNow ->
                        viewModel.saveCustomRoutine(
                            id = id,
                            name = name,
                            schedules = schedules,
                            applyNow = applyNow
                        )
                    },
                    onDeleteCustomRoutine = { viewModel.deleteCustomRoutine(it) }
                )
            }
        }
    }

    if (state.showAuthDialog && state.isConnected && !state.isAuthenticated) {
        BluetoothAuthDialog(
            isAuthenticating = state.isAuthenticating,
            errorMessage = state.authError,
            onSubmit = { password -> viewModel.submitAuthPassword(password) },
            onDisconnect = { viewModel.disconnectDevice() }
        )
    }

    if (showBtDialog) {
        BluetoothStatusDialog(
            state = state,
            onDismiss = { showBtDialog = false },
            onReconnect = {
                showBtDialog = false
                onRequestBluetoothConnect()
            },
            onDisconnect = {
                showBtDialog = false
                viewModel.disconnectDevice()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartPetTopBar(
    state: FeederUiState,
    onBluetoothPillClick: () -> Unit,
    onQuickSyncClock: () -> Unit
) {
    val extended = LocalSmartPetColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "btPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "btDotAlpha"
    )

    val profileSubtitle = remember(state.selectedDogSize, state.weightLimitGrams) {
        val sizeLabel = state.selectedDogSize?.label ?: "Personalizado"
        "$sizeLabel · ${state.weightLimitGrams} g"
    }

    val (btLabel, btColor, btContainer) = when {
        state.isConnected && state.isAuthenticated -> Triple("Conectado", extended.connected, extended.connectedContainer)
        state.isConnected -> Triple("Bloqueado", extended.warning, extended.warningContainer)
        state.isConnecting -> Triple("Conectando", extended.warning, extended.warningContainer)
        else -> Triple("Conectar", extended.emergency, extended.emergencyContainer)
    }

    val isRtcSynced = !state.rtcSyncedText.equals("Sin sincronizar", ignoreCase = true)

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    extended.accentGradientStart,
                                    extended.accentGradientMid,
                                    extended.accentGradientEnd
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = SmartPetIcons.Paw,
                        contentDescription = "SmartPet",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = "SmartPet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = profileSubtitle,
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onBluetoothPillClick),
                shape = RoundedCornerShape(50),
                color = btContainer,
                border = BorderStroke(1.dp, btColor.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                btColor.copy(
                                    alpha = if (state.isConnected || state.isConnecting) pulseAlpha else 1f
                                )
                            )
                    )
                    Icon(
                        imageVector = SmartPetIcons.Bluetooth,
                        contentDescription = "Bluetooth",
                        tint = btColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = btLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = btColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(onClick = onQuickSyncClock) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = SmartPetIcons.Clock,
                        contentDescription = "Sincronizar reloj DS3231",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isRtcSynced) extended.connected else extended.warning)
                    )
                }
            }
        }
    )
}

@Composable
private fun SmartPetBottomBar(
    selectedTab: SmartPetTab,
    onSelectTab: (SmartPetTab) -> Unit
) {
    val extended = LocalSmartPetColors.current

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            SmartPetTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun BluetoothStatusDialog(
    state: FeederUiState,
    onDismiss: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val extended = LocalSmartPetColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = SmartPetIcons.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "ComederoESP32",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Estado actual: ${state.connectionStatus}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Reloj DS3231: ${state.rtcSyncedText}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onReconnect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("Reconectar")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state.isConnected) {
                    TextButton(
                        onClick = onDisconnect,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = extended.emergency
                        )
                    ) {
                        Text("Desconectar")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }
        }
    )
}

@Composable
private fun BluetoothAuthDialog(
    isAuthenticating: Boolean,
    errorMessage: String?,
    onSubmit: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    val extended = LocalSmartPetColors.current
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Acceso al Comedero",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ingresa la contraseña para desbloquear las acciones de ComederoESP32. Se envía encriptada (SHA-256).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    enabled = !isAuthenticating,
                    isError = errorMessage != null,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isAuthenticating) onSubmit(password)
                        }
                    ),
                    trailingIcon = {
                        TextButton(
                            onClick = { passwordVisible = !passwordVisible },
                            enabled = !isAuthenticating
                        ) {
                            Text(
                                text = if (passwordVisible) "Ocultar" else "Ver",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(password) },
                enabled = !isAuthenticating && password.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isAuthenticating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificando...")
                } else {
                    Text("Desbloquear")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDisconnect,
                enabled = !isAuthenticating,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = extended.emergency
                )
            ) {
                Text("Desconectar")
            }
        }
    )
}
