package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.CalculatorDraftEntity
import com.example.domain.CalculatorDraftData
import com.example.domain.CalculatorRequirement
import com.example.domain.GradeCutoff
import com.example.domain.RequirementInputMode
import com.example.domain.ScoreCalculatorEngine
import com.example.domain.ScoreItem
import com.example.domain.TargetStatus
import com.example.ui.components.formatNumberClean
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.IskolarZViewModel
import java.util.Locale

private data class RawScoreItemState(
    val id: Int,
    val label: String,
    val earnedInput: String,
    val totalInput: String
)

private data class RequirementEditorState(
    val id: Int,
    val name: String,
    val weightInput: String,
    val inputMode: RequirementInputMode,
    val weightedScoreInput: String,
    val percentageInput: String,
    val items: List<RawScoreItemState>,
    val isPending: Boolean
)

private data class CutoffEditorState(
    val grade: String,
    val minScoreInput: String
)

private fun parseCleanDouble(raw: String): Double? {
    val d = raw.trim().toDoubleOrNull() ?: return null
    return if (d.isFinite()) d else null
}

@Composable
fun CalculatorDraftEditDialog(
    draft: CalculatorDraftEntity?,
    viewModel: IskolarZViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val editorKey = draft?.id ?: -1
    var draftName by remember(editorKey) { mutableStateOf(draft?.draftName ?: "") }
    var showScaleEditor by remember { mutableStateOf(false) }

    val initialData = remember(editorKey, draft?.requirementsJson) {
        if (draft != null) {
            viewModel.parseCalculatorDraft(draft.requirementsJson)
        } else {
            ScoreCalculatorEngine.defaultFallbackDraft()
        }
    }

    var nextRowId by remember(editorKey) { mutableStateOf(initialData.requirements.size + 1) }
    var nextItemId by remember(editorKey) {
        val totalItems = initialData.requirements.sumOf { maxOf(1, it.items.size) }
        mutableStateOf(totalItems + 1)
    }

    val rowStates = remember(editorKey, initialData) {
        var rowCounter = 1
        var itemCounter = 1
        mutableStateListOf<RequirementEditorState>().apply {
            initialData.requirements.forEach { req ->
                val rawItems = if (req.items.isNotEmpty()) {
                    req.items.map { item ->
                        RawScoreItemState(
                            id = itemCounter++,
                            label = item.label,
                            earnedInput = if (item.total > 0.0 || item.earned > 0.0) formatNumberClean(item.earned, 2) else "",
                            totalInput = if (item.total > 0.0) formatNumberClean(item.total, 2) else ""
                        )
                    }
                } else {
                    listOf(RawScoreItemState(id = itemCounter++, label = "Item 1", earnedInput = "", totalInput = ""))
                }
                add(
                    RequirementEditorState(
                        id = rowCounter++,
                        name = req.name,
                        weightInput = if (req.weightPercentage == 0.0) "" else formatNumberClean(req.weightPercentage, 2),
                        inputMode = req.inputMode,
                        weightedScoreInput = if (req.inputMode == RequirementInputMode.WEIGHTED && !req.isPending) {
                            formatNumberClean(req.scorePercentage, 2)
                        } else {
                            ""
                        },
                        percentageInput = req.percentageInput?.let { formatNumberClean(it, 2) } ?: "",
                        items = rawItems,
                        isPending = req.isPending
                    )
                )
            }
        }
    }

    val scaleStates = remember(editorKey, initialData) {
        mutableStateListOf<CutoffEditorState>().apply {
            ScoreCalculatorEngine.normalizeScale(initialData.gradingScale).forEach { cutoff ->
                add(
                    CutoffEditorState(
                        grade = cutoff.grade,
                        minScoreInput = formatNumberClean(cutoff.minScore, 2)
                    )
                )
            }
        }
    }

    fun buildDraftData(): CalculatorDraftData {
        val reqs = rowStates.map { row ->
            val weight = parseCleanDouble(row.weightInput)?.coerceAtLeast(0.0) ?: 0.0
            val gradedScoreItems = row.items.mapNotNull { item ->
                val earned = parseCleanDouble(item.earnedInput)?.coerceAtLeast(0.0)
                val total = parseCleanDouble(item.totalInput)?.coerceAtLeast(0.0)
                if (earned != null && total != null && total > 0.0) {
                    ScoreItem(label = item.label.ifBlank { "Item" }, earned = earned, total = total)
                } else {
                    null
                }
            }
            val pctVal = parseCleanDouble(row.percentageInput)?.coerceAtLeast(0.0)
            val weightedVal = parseCleanDouble(row.weightedScoreInput)?.coerceAtLeast(0.0) ?: 0.0
            val autoPending = row.isPending || when (row.inputMode) {
                RequirementInputMode.RAW_ITEMS -> gradedScoreItems.isEmpty()
                RequirementInputMode.PERCENTAGE -> pctVal == null
                RequirementInputMode.WEIGHTED -> parseCleanDouble(row.weightedScoreInput) == null
            }
            CalculatorRequirement(
                name = row.name.trim().ifEmpty { "Requirement" },
                weightPercentage = weight,
                inputMode = row.inputMode,
                scorePercentage = weightedVal,
                percentageInput = pctVal,
                items = if (row.inputMode == RequirementInputMode.RAW_ITEMS) {
                    gradedScoreItems
                } else {
                    emptyList()
                },
                isPending = autoPending
            )
        }
        val fallbackByGrade = ScoreCalculatorEngine.DEFAULT_UPM_SCALE.associateBy { it.grade }
        val scale = scaleStates.map { c ->
            val min = parseCleanDouble(c.minScoreInput)
                ?: fallbackByGrade[c.grade]?.minScore
                ?: 0.0
            GradeCutoff(c.grade, min)
        }.ifEmpty { ScoreCalculatorEngine.DEFAULT_UPM_SCALE }

        return CalculatorDraftData(requirements = reqs, gradingScale = scale)
    }

    fun applyPreset(preset: List<GradeCutoff>) {
        scaleStates.clear()
        preset.forEach { cutoff ->
            scaleStates.add(CutoffEditorState(cutoff.grade, formatNumberClean(cutoff.minScore, 2)))
        }
    }

    val livePair by remember {
        derivedStateOf {
            val data = buildDraftData()
            data to ScoreCalculatorEngine.evaluate(data)
        }
    }
    val liveDraftData = livePair.first
    val eval = livePair.second

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(2.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        ) {
            Column(modifier = Modifier.imePadding().padding(14.dp)) {
                Text(
                    text = if (draft == null) "NEW SCORE DRAFT" else "EDIT SCORE DRAFT",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    label = { Text("Course / Draft Name (e.g. CMSC 123)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ASSESSMENT COMPONENTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    TextButton(
                        onClick = {
                            val newId = ++nextRowId
                            rowStates.add(
                                RequirementEditorState(
                                    id = newId,
                                    name = "Component ${rowStates.size + 1}",
                                    weightInput = "10",
                                    inputMode = RequirementInputMode.RAW_ITEMS,
                                    weightedScoreInput = "",
                                    percentageInput = "",
                                    items = listOf(
                                        RawScoreItemState(
                                            id = ++nextItemId,
                                            label = "Item 1",
                                            earnedInput = "",
                                            totalInput = ""
                                        )
                                    ),
                                    isPending = false
                                )
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("+ Add Row", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = rowStates,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "requirement_editor" }
                    ) { index, item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = item.name,
                                        onValueChange = { rowStates[index] = item.copy(name = it) },
                                        placeholder = { Text("Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.5f),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    OutlinedTextField(
                                        value = item.weightInput,
                                        onValueChange = { raw ->
                                            val parsed = parseCleanDouble(raw)
                                            val cleaned = when {
                                                raw.isEmpty() || raw == "." -> raw
                                                parsed == null || parsed < 0.0 -> item.weightInput
                                                parsed > 100.0 -> "100"
                                                else -> raw
                                            }
                                            rowStates[index] = item.copy(weightInput = cleaned)
                                        },
                                        label = { Text("Wt %", fontSize = 10.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (rowStates.size > 1) {
                                                rowStates.removeAt(index)
                                            } else {
                                                Toast.makeText(context, "At least 1 component is required.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Delete Row",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Input mode selector chips: Raw / % / Pts
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        RequirementInputMode.RAW_ITEMS to "Raw Scores",
                                        RequirementInputMode.PERCENTAGE to "Percent %",
                                        RequirementInputMode.WEIGHTED to "Weighted Pts"
                                    ).forEach { (mode, label) ->
                                        val selected = item.inputMode == mode
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(
                                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.background,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    rowStates[index] = item.copy(
                                                        inputMode = mode,
                                                        isPending = false
                                                    )
                                                }
                                                .padding(vertical = 5.dp, horizontal = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                when (item.inputMode) {
                                    RequirementInputMode.RAW_ITEMS -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            item.items.forEachIndexed { itemIdx, subItem ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    OutlinedTextField(
                                                        value = subItem.label,
                                                        onValueChange = { v ->
                                                            val updated = item.items.toMutableList()
                                                            updated[itemIdx] = subItem.copy(label = v)
                                                            rowStates[index] = item.copy(items = updated, isPending = false)
                                                        },
                                                        placeholder = { Text("Quiz 1", fontSize = 11.sp) },
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1.2f)
                                                    )
                                                    OutlinedTextField(
                                                        value = subItem.earnedInput,
                                                        onValueChange = { v ->
                                                            val updated = item.items.toMutableList()
                                                            updated[itemIdx] = subItem.copy(earnedInput = v)
                                                            rowStates[index] = item.copy(items = updated, isPending = false)
                                                        },
                                                        label = { Text("Score", fontSize = 9.sp) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        singleLine = true,
                                                        modifier = Modifier.weight(0.8f)
                                                    )
                                                    Text("/", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                    OutlinedTextField(
                                                        value = subItem.totalInput,
                                                        onValueChange = { v ->
                                                            val updated = item.items.toMutableList()
                                                            updated[itemIdx] = subItem.copy(totalInput = v)
                                                            rowStates[index] = item.copy(items = updated, isPending = false)
                                                        },
                                                        label = { Text("Total", fontSize = 9.sp) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        singleLine = true,
                                                        modifier = Modifier.weight(0.8f)
                                                    )
                                                    if (item.items.size > 1) {
                                                        IconButton(
                                                            onClick = {
                                                                val updated = item.items.toMutableList()
                                                                updated.removeAt(itemIdx)
                                                                rowStates[index] = item.copy(items = updated)
                                                            },
                                                            modifier = Modifier.size(26.dp)
                                                        ) {
                                                            Icon(
                                                                Icons.Default.Close,
                                                                contentDescription = "Remove score",
                                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = {
                                                        val updated = item.items + RawScoreItemState(
                                                            id = ++nextItemId,
                                                            label = "Item ${item.items.size + 1}",
                                                            earnedInput = "",
                                                            totalInput = ""
                                                        )
                                                        rowStates[index] = item.copy(items = updated)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Add Item", fontSize = 11.sp)
                                                }
                                                val reqEval = eval.requirementEvals.getOrNull(index)
                                                Text(
                                                    text = if (reqEval?.isGraded == true) {
                                                        "${String.format(Locale.US, "%.1f", reqEval.componentPercent)}% (${formatNumberClean(reqEval.weightedContribution, 2)} pts)"
                                                    } else {
                                                        "Pending (leave blank)"
                                                    },
                                                    fontSize = 10.sp,
                                                    color = if (reqEval?.isGraded == true) MaterialTheme.colorScheme.secondary else WarningOrange,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }

                                    RequirementInputMode.PERCENTAGE -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = item.percentageInput,
                                                onValueChange = { v ->
                                                    rowStates[index] = item.copy(percentageInput = v, isPending = false)
                                                },
                                                label = { Text("Score % (blank = pending)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val reqEval = eval.requirementEvals.getOrNull(index)
                                            Text(
                                                text = if (reqEval?.isGraded == true) {
                                                    "${formatNumberClean(reqEval.weightedContribution, 2)} pts"
                                                } else {
                                                    "Pending"
                                                },
                                                fontSize = 11.sp,
                                                color = if (reqEval?.isGraded == true) MaterialTheme.colorScheme.secondary else WarningOrange,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }

                                    RequirementInputMode.WEIGHTED -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = item.weightedScoreInput,
                                                onValueChange = { v ->
                                                    rowStates[index] = item.copy(weightedScoreInput = v, isPending = false)
                                                },
                                                label = { Text("Points Earned (blank = pending)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            val reqEval = eval.requirementEvals.getOrNull(index)
                                            Text(
                                                text = if (reqEval?.isGraded == true) {
                                                    "${String.format(Locale.US, "%.1f", reqEval.componentPercent)}%"
                                                } else {
                                                    "Pending"
                                                },
                                                fontSize = 11.sp,
                                                color = if (reqEval?.isGraded == true) MaterialTheme.colorScheme.secondary else WarningOrange,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Collapsible custom UP grading scale editor
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showScaleEditor = !showScaleEditor },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "UP GRADING SCALE CUTOFFS",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Icon(
                                        imageVector = if (showScaleEditor) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = "Toggle Scale Editor",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                AnimatedVisibility(visible = showScaleEditor) {
                                    Column(modifier = Modifier.padding(top = 8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { applyPreset(ScoreCalculatorEngine.DEFAULT_UPM_SCALE) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp)
                                            ) {
                                                Text("93 / 60", fontSize = 10.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { applyPreset(ScoreCalculatorEngine.STRICT_UP_SCALE) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp)
                                            ) {
                                                Text("96 / 60", fontSize = 10.sp)
                                            }
                                            OutlinedButton(
                                                onClick = { applyPreset(ScoreCalculatorEngine.LENIENT_UP_SCALE) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(vertical = 4.dp, horizontal = 4.dp)
                                            ) {
                                                Text("92 / 55", fontSize = 10.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        // Display 2 cutoffs per row
                                        scaleStates.chunked(2).forEachIndexed { chunkIdx, pair ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                pair.forEachIndexed { innerIdx, cutoff ->
                                                    val sIdx = chunkIdx * 2 + innerIdx
                                                    OutlinedTextField(
                                                        value = cutoff.minScoreInput,
                                                        onValueChange = { v ->
                                                            scaleStates[sIdx] = cutoff.copy(minScoreInput = v)
                                                        },
                                                        label = { Text(cutoff.grade, fontSize = 10.sp) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        singleLine = true,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Live summary & "What do I need?" solver
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Weight Sum:", fontSize = 11.sp)
                            Text(
                                text = "${formatNumberClean(eval.totalWeight, 2)}% / 100%",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (eval.isWeightValid) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                            )
                        }
                        if (eval.remainingWeight > 0.01) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Current Standing (${formatNumberClean(eval.gradedWeight, 1)}% graded):", fontSize = 11.sp)
                                Text(
                                    text = if (eval.gradedWeight > 0.0) {
                                        "${String.format(Locale.US, "%.2f", eval.currentStandingPercent)}% (${eval.currentUpGrade})"
                                    } else {
                                        "—"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Final Weighted Score:", fontSize = 11.sp)
                                Text(
                                    text = "${String.format(Locale.US, "%.2f", eval.overallPercent)}% → ${eval.overallUpGrade}",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        if (eval.targetsNeeded.isNotEmpty() && eval.remainingWeight > 0.01) {
                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "NEEDED ON REMAINING ${formatNumberClean(eval.remainingWeight, 1)}%:",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            eval.targetsNeeded.chunked(3).forEach { trio ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    trio.forEach { target ->
                                        val txt = when (target.status) {
                                            TargetStatus.SECURED -> "${target.targetGrade}: ✓"
                                            TargetStatus.ACHIEVABLE -> "${target.targetGrade}: ${String.format(Locale.US, "%.1f", target.neededPercent ?: 0.0)}%"
                                            TargetStatus.UNREACHABLE -> "${target.targetGrade}: >100%"
                                        }
                                        val color = when (target.status) {
                                            TargetStatus.SECURED -> MaterialTheme.colorScheme.secondary
                                            TargetStatus.ACHIEVABLE -> MaterialTheme.colorScheme.onSurface
                                            TargetStatus.UNREACHABLE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        }
                                        Text(
                                            text = txt,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = color,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (draftName.trim().isBlank()) {
                                Toast.makeText(context, "Draft name is required", Toast.LENGTH_SHORT).show()
                            } else if (!eval.isWeightValid) {
                                Toast.makeText(
                                    context,
                                    "Total weight sum must be 100%. Current: ${formatNumberClean(eval.totalWeight, 2)}%",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                viewModel.saveCalculatorDraft(
                                    id = draft?.id ?: 0,
                                    name = draftName,
                                    draftData = liveDraftData
                                )
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Draft", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
