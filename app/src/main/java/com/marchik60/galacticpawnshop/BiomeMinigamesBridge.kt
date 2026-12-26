package com.marchik60.galacticpawnshop

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun SpaceArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = activeTool.id,
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onTimeExpired: (() -> Unit)? = null
) {
    UnifiedBiomeUniqueStage(
        locationId = LocationId.SPACE,
        biome = ArenaBiome.SPACE,
        item = item,
        activeTool = activeTool,
        toolBroken = toolBroken,
        artRes = artRes,
        toolRes = toolRes,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onCloseFullScreen = onCloseFullScreen,
        onProgressStep = onProgressStep,
        onStageComplete = onStageComplete,
        onTimeExpired = onTimeExpired
    )
}

@Composable
fun SeaArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = activeTool.id,
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onTimeExpired: (() -> Unit)? = null
) {
    UnifiedBiomeUniqueStage(
        locationId = LocationId.SEA,
        biome = ArenaBiome.SEA,
        item = item,
        activeTool = activeTool,
        toolBroken = toolBroken,
        artRes = artRes,
        toolRes = toolRes,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onCloseFullScreen = onCloseFullScreen,
        onProgressStep = onProgressStep,
        onStageComplete = onStageComplete,
        onTimeExpired = onTimeExpired
    )
}

@Composable
fun WinterArtifactMiniGame(
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>> = emptyList(),
    selectedToolId: String = activeTool.id,
    onSelectTool: (String) -> Unit = {},
    onRepairCurrentTool: (() -> Unit)? = null,
    onCloseFullScreen: (() -> Unit)? = null,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onTimeExpired: (() -> Unit)? = null
) {
    UnifiedBiomeUniqueStage(
        locationId = LocationId.WINTER,
        biome = ArenaBiome.WINTER,
        item = item,
        activeTool = activeTool,
        toolBroken = toolBroken,
        artRes = artRes,
        toolRes = toolRes,
        availableTools = availableTools,
        selectedToolId = selectedToolId,
        onSelectTool = onSelectTool,
        onRepairCurrentTool = onRepairCurrentTool,
        onCloseFullScreen = onCloseFullScreen,
        onProgressStep = onProgressStep,
        onStageComplete = onStageComplete,
        onTimeExpired = onTimeExpired
    )
}

/**
 * Общая оболочка: берёт одну из 24 уникальных игр локации из MinigameRegistry (UniqueMinigames_6.kt),
 * отображает HUD биома с выбором инструментов и запускает логическую мини-игру с таймером 01:00.
 */
@Composable
private fun UnifiedBiomeUniqueStage(
    locationId: LocationId,
    biome: ArenaBiome,
    item: RepairItemInstance,
    activeTool: ToolSpec,
    toolBroken: Boolean,
    artRes: Int,
    toolRes: Int,
    availableTools: List<Pair<ToolSpec, OwnedToolState?>>,
    selectedToolId: String,
    onSelectTool: (String) -> Unit,
    onRepairCurrentTool: (() -> Unit)?,
    onCloseFullScreen: (() -> Unit)?,
    onProgressStep: (Float) -> Unit,
    onStageComplete: () -> Unit,
    onTimeExpired: (() -> Unit)?
) {
    val context = LocalContext.current
    val prefs = remember { GamePrefsStorage(context) }

    val spec = remember(item.uid, item.activeDamage, locationId) {
        val fakeArtifact = ArtifactSpec(
            id = item.artifact.id,
            name = item.artifact.name,
            lore = item.artifact.lore,
            baseValue = item.artifact.baseValue,
            rarity = item.artifact.rarity,
            locationId = locationId,
            drawableName = item.artifact.drawableName,
            primaryDamage = item.activeDamage,
            secondaryDamage = item.activeDamage,
            junkyardOnly = item.artifact.junkyardOnly,
            minigameId = item.artifact.minigameId
        )
        MinigameRegistry.forArtifact(fakeArtifact, item.activeDamage, prefs)
    }

    var localProgress by remember(item.uid, spec.id) { mutableFloatStateOf(0f) }
    var finished by remember(item.uid, spec.id) { mutableStateOf(false) }

    val biomeTag = when (biome) {
        ArenaBiome.SPACE -> "ОРБИТАЛЬНЫЙ ДОК // ИГРА #${spec.slotIndex + 1}/24"
        ArenaBiome.SEA -> "ГЛУБОКОВОДНЫЙ ШЛЮЗ // ИГРА #${spec.slotIndex + 1}/24"
        ArenaBiome.WINTER -> "ПОЛЯРНАЯ ЛАБОРАТОРИЯ // ИГРА #${spec.slotIndex + 1}/24"
        ArenaBiome.JUNKYARD -> "ПРОМЗОНА // ИГРА #${spec.slotIndex + 1}/24"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ModernMiniGameHud(
            title = spec.title,
            progress = localProgress,
            accent = spec.accentColor,
            artRes = artRes,
            toolRes = toolRes,
            broken = toolBroken,
            biomeTag = biomeTag,
            availableTools = availableTools,
            selectedToolId = selectedToolId,
            onSelectTool = onSelectTool,
            onRepairCurrentTool = onRepairCurrentTool,
            onClose = onCloseFullScreen
        )

        ArtifactMinigameStage(
            spec = spec,
            speedMultiplier = if (toolBroken) 0.45f else activeTool.speedMultiplier,
            timeLimitSec = 60,
            onTimeExpired = {
                if (!finished) {
                    finished = true
                    if (onTimeExpired != null) onTimeExpired() else onStageComplete()
                }
            },
            onSkipWithAd = {
                if (!finished) {
                    finished = true
                    localProgress = 1f
                    onProgressStep(10f)
                    onStageComplete()
                }
            },
            onProgressDelta = { delta ->
                if (!finished && !toolBroken) {
                    localProgress = (localProgress + delta).coerceIn(0f, 1f)
                    onProgressStep(delta * activeTool.speedMultiplier)
                    if (localProgress >= 1f) {
                        finished = true
                        onStageComplete()
                    }
                }
            }
        )
    }
}
