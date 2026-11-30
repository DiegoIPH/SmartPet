package com.example.smartpet.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartpet.DogSize
import com.example.smartpet.FeederUiState
import com.example.smartpet.MAX_WEIGHT_GRAMS
import com.example.smartpet.MIN_WEIGHT_GRAMS
import com.example.smartpet.formatLbsForFirmware
import com.example.smartpet.gramsToLbs
import com.example.smartpet.ui.icons.SmartPetIcons
import com.example.smartpet.ui.theme.LocalSmartPetColors
import com.example.smartpet.ui.theme.TabularNumberStyle
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: FeederUiState,
    onDispenseNow: () -> Unit,
    onRequestConnect: () -> Unit,
    onSelectDogSize: (DogSize) -> Unit,
    onUpdateWeightLimitGrams: (Int) -> Unit,
    onOpenRoutinesTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "weight_status") {
            WeightStatusCard(
                weightGrams = state.weightGrams,
                weightLbs = state.weightLbs,
                weightLimitGrams = state.weightLimitGrams,
                isEmpty = state.isBowlEmpty
            )
        }

        item(key = "bowl_gauge") {
            BowlGaugeCard(
                state = state,
                onDispenseNow = onDispenseNow,
                onRequestConnect = onRequestConnect
            )
        }

        item(key = "dog_size") {
            DogSizeSelectorCard(
                selectedSize = state.selectedDogSize,
                currentLimitGrams = state.weightLimitGrams,
                onSelectDogSize = onSelectDogSize,
                onUpdateWeightLimitGrams = onUpdateWeightLimitGrams
            )
        }

        item(key = "next_meal") {
            NextMealSummaryCard(
                routineName = state.activeRoutineName,
                schedules = state.activeSchedules,
                onOpenRoutinesTab = onOpenRoutinesTab
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WeightStatusCard(
    weightGrams: Int,
    weightLbs: Float,
    weightLimitGrams: Int,
    isEmpty: Boolean
) {
    val extended = LocalSmartPetColors.current
    val isFull = !isEmpty && weightLimitGrams > 0 && weightGrams >= weightLimitGrams

    val containerColor by animateColorAsState(
        targetValue = if (isEmpty) extended.emergencyContainer else MaterialTheme.colorScheme.surfaceVariant,
        label = "weightCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isEmpty) extended.emergency.copy(alpha = 0.7f) else extended.cardBorder,
        label = "weightCardBorder"
    )
    val accentColor = when {
        isEmpty -> extended.emergency
        isFull -> extended.connected
        else -> extended.serving
    }
    val iconContainer = when {
        isEmpty -> extended.emergency.copy(alpha = 0.2f)
        isFull -> extended.connectedContainer
        else -> extended.servingContainer
    }
    val badgeText = when {
        isEmpty -> "VACÍO"
        isFull -> "LLENO"
        else -> "CON COMIDA"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isEmpty) Icons.Rounded.Warning else SmartPetIcons.Bowl,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column {
                    Text(
                        text = "PESO ACTUAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isEmpty) extended.emergency else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isEmpty) "Sin comida" else "$weightGrams g",
                        style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isEmpty) {
                            "0 g · No hay comida en el plato"
                        } else {
                            "${formatLbsForFirmware(weightLbs)} lbs"
                        },
                        style = MaterialTheme.typography.bodyMedium.merge(TabularNumberStyle),
                        color = if (isEmpty) extended.emergency else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = iconContainer,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun BowlGaugeCard(
    state: FeederUiState,
    onDispenseNow: () -> Unit,
    onRequestConnect: () -> Unit
) {
    val extended = LocalSmartPetColors.current
    val haptic = LocalHapticFeedback.current

    val rawProgress = if (state.weightLimitGrams > 0) {
        (state.weightGrams.toFloat() / state.weightLimitGrams.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "bowlProgress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "servingPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val (badgeLabel, badgeColor, badgeContainer) = when {
        !state.isConnected -> Triple("DESCONECTADO", extended.warning, extended.warningContainer)
        state.isDispensing || state.feederStatus == "SIRVIENDO" -> Triple(
            state.feederStatus.ifBlank { "SIRVIENDO" },
            extended.serving,
            extended.servingContainer
        )
        state.feederStatus.startsWith("LIMITE_") -> Triple(
            "PLATO LLENO",
            extended.connected,
            extended.connectedContainer
        )
        state.feederStatus.startsWith("ERR_") || state.feederStatus == "TIEMPO_AGOTADO" -> Triple(
            state.feederStatus,
            extended.emergency,
            extended.emergencyContainer
        )
        state.isBowlEmpty -> Triple(
            "SIN COMIDA",
            extended.emergency,
            extended.emergencyContainer
        )
        else -> Triple(
            state.feederStatus.ifBlank { "LISTO" },
            extended.connected,
            extended.connectedContainer
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PLATO",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    badgeColor.copy(
                                        alpha = if (state.isDispensing) pulseAlpha else 1f
                                    )
                                )
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.surface
                val gradientColors = listOf(
                    extended.accentGradientStart,
                    extended.accentGradientMid,
                    extended.serving
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val inset = strokeWidth / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val startAngle = 135f
                    val sweepMax = 270f

                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = sweepMax,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val sweep = (sweepMax * animatedProgress).coerceAtLeast(
                        if (state.weightGrams > 0) 6f else 0f
                    )
                    if (sweep > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(colors = gradientColors),
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = SmartPetIcons.Bowl,
                        contentDescription = null,
                        tint = if (state.isBowlEmpty) extended.emergency else extended.accentGradientEnd,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${state.weightGrams} g",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Objetivo: ${state.weightLimitGrams} g · ${formatLbsForFirmware(state.weightLimitLbs)} lbs",
                        style = MaterialTheme.typography.bodyMedium.merge(
                            TabularNumberStyle.copy(fontWeight = FontWeight.Medium)
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.isBowlEmpty) "Sin comida" else "${(rawProgress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = if (state.isBowlEmpty) extended.emergency else extended.serving
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val buttonBrush = if (state.isConnected && !state.isDispensing) {
                Brush.horizontalGradient(
                    colors = listOf(
                        extended.accentGradientStart,
                        extended.accentGradientMid,
                        extended.accentGradientEnd
                    )
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surface
                    )
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(buttonBrush)
                    .then(
                        if (!state.isConnected || state.isDispensing) {
                            Modifier.border(
                                width = 1.dp,
                                color = if (state.isDispensing) extended.serving else extended.cardBorder,
                                shape = RoundedCornerShape(50)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable(enabled = !state.isDispensing) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (state.isConnected) {
                            onDispenseNow()
                        } else {
                            onRequestConnect()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when {
                        state.isDispensing -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = extended.serving
                            )
                            Text(
                                text = "Sirviendo porción...",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.serving
                            )
                        }
                        !state.isConnected -> {
                            Icon(
                                imageVector = SmartPetIcons.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Conectar ComederoESP32",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = SmartPetIcons.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Dispensar ahora (${state.weightLimitGrams} g)",
                                style = MaterialTheme.typography.labelLarge.merge(TabularNumberStyle),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DogSizeSelectorCard(
    selectedSize: DogSize?,
    currentLimitGrams: Int,
    onSelectDogSize: (DogSize) -> Unit,
    onUpdateWeightLimitGrams: (Int) -> Unit
) {
    val extended = LocalSmartPetColors.current
    val haptic = LocalHapticFeedback.current
    var showFineTune by rememberSaveable { mutableStateOf(false) }
    var draftGrams by remember { mutableIntStateOf(currentLimitGrams) }

    LaunchedEffect(currentLimitGrams) {
        draftGrams = currentLimitGrams
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TAMAÑO DEL PERRO",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = selectedSize?.label ?: "Personalizada ($currentLimitGrams g)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DogSize.entries.forEach { size ->
                    val isSelected = selectedSize == size
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        label = "dogCardBg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extended.cardBorder
                        },
                        label = "dogCardBorder"
                    )
                    val iconSize = when (size) {
                        DogSize.SMALL -> 20.dp
                        DogSize.MEDIUM -> 25.dp
                        DogSize.LARGE -> 30.dp
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDogSize(size)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = bgColor,
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.height(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = SmartPetIcons.Paw,
                                    contentDescription = size.label,
                                    tint = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = size.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = size.weightRange,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${size.targetGrams} g",
                                style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                                color = if (isSelected) {
                                    extended.serving
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = "${size.formattedLbs} lbs",
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFineTune = !showFineTune }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ajuste fino ($MIN_WEIGHT_GRAMS–$MAX_WEIGHT_GRAMS g)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showFineTune) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = "Alternar ajuste fino",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = showFineTune) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$draftGrams g",
                            style = MaterialTheme.typography.titleLarge.merge(TabularNumberStyle),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = "${formatLbsForFirmware(gramsToLbs(draftGrams))} lbs",
                                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Slider(
                        value = draftGrams.toFloat(),
                        onValueChange = { raw ->
                            val stepped = ((raw / 25f).roundToInt() * 25)
                                .coerceIn(MIN_WEIGHT_GRAMS, MAX_WEIGHT_GRAMS)
                            draftGrams = stepped
                        },
                        valueRange = MIN_WEIGHT_GRAMS.toFloat()..MAX_WEIGHT_GRAMS.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = {
                                draftGrams = (draftGrams - 25).coerceAtLeast(MIN_WEIGHT_GRAMS)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("-25 g", style = MaterialTheme.typography.labelMedium)
                        }

                        FilledTonalButton(
                            onClick = {
                                draftGrams = (draftGrams + 25).coerceAtMost(MAX_WEIGHT_GRAMS)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("+25 g", style = MaterialTheme.typography.labelMedium)
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdateWeightLimitGrams(draftGrams)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Aplicar")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NextMealSummaryCard(
    routineName: String,
    schedules: List<String>,
    onOpenRoutinesTab: () -> Unit
) {
    val extended = LocalSmartPetColors.current
    val nextMealText = remember(schedules) { computeNextMealLabel(schedules) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = SmartPetIcons.Clock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "PRÓXIMA COMIDA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = nextMealText,
                            style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(onClick = onOpenRoutinesTab) {
                    Text("Rutinas")
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = routineName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (schedules.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schedules.forEach { time ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extended.cardBorder)
                        ) {
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeNextMealLabel(schedules: List<String>): String {
    if (schedules.isEmpty()) return "Sin horarios activos"
    val cal = Calendar.getInstance()
    val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

    val parsed = schedules.mapNotNull { time ->
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
        Triple(h * 60 + m, h, m)
    }.sortedBy { it.first }

    if (parsed.isEmpty()) return "Sin horarios activos"

    val todayNext = parsed.firstOrNull { it.first > nowMinutes }
    return if (todayNext != null) {
        String.format(Locale.US, "Hoy · %02d:%02d", todayNext.second, todayNext.third)
    } else {
        val firstTomorrow = parsed.first()
        String.format(Locale.US, "Mañana · %02d:%02d", firstTomorrow.second, firstTomorrow.third)
    }
}
