package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AcademicCalculator
import com.example.domain.GwaPlannerEngine
import com.example.domain.GwaStats
import com.example.domain.GwaTargetRequirement
import com.example.domain.PlannedCourse
import com.example.domain.TargetStatus
import java.util.Locale

private data class PlannedCourseDraftRow(
    val id: Int,
    val name: String,
    val unitsText: String,
    val targetGrade: String
)

private val PLANNER_GRADE_OPTIONS = AcademicCalculator.VALID_GRADES.filter {
    AcademicCalculator.isGwaIncludedGrade(it)
}

private val QUICK_UNIT_OPTIONS = listOf("3", "4", "5")

private fun starterPlannedRows(): List<PlannedCourseDraftRow> = listOf(
    PlannedCourseDraftRow(id = 1, name = "Course 1", unitsText = "3", targetGrade = "1.25"),
    PlannedCourseDraftRow(id = 2, name = "Course 2", unitsText = "3", targetGrade = "1.50"),
    PlannedCourseDraftRow(id = 3, name = "Course 3", unitsText = "3", targetGrade = "1.25")
)

@Composable
fun GwaWhatIfPlanner(
    stats: GwaStats,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val rows = remember {
        mutableStateListOf<PlannedCourseDraftRow>().apply {
            addAll(starterPlannedRows())
        }
    }
    var nextRowId by remember { mutableIntStateOf(4) }

    val projection by remember(stats.overallGwa, stats.totalAcademicUnitsForGwa) {
        derivedStateOf {
            val plannedCourses = rows.mapNotNull { row ->
                val units = row.unitsText.toDoubleOrNull()
                val targetGrade = row.targetGrade.toDoubleOrNull()
                if (units != null && units.isFinite() && units > 0.0 && targetGrade != null && targetGrade.isFinite()) {
                    PlannedCourse(
                        id = row.id,
                        name = row.name.ifBlank { "Course ${row.id}" },
                        units = units,
                        targetGrade = targetGrade
                    )
                } else {
                    null
                }
            }
            GwaPlannerEngine.project(
                currentGwa = stats.overallGwa,
                currentGwaUnits = stats.totalAcademicUnitsForGwa,
                plannedCourses = plannedCourses
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "planner_projection", contentType = "planner_summary") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROJECTED CUMULATIVE GWA",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (projection.currentGwaUnits + projection.plannedUnits > 0.0) {
                                    String.format(Locale.US, "%.4f", projection.projectedGwa)
                                } else {
                                    "0.0000"
                                },
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            if (projection.projectedHonor.isNotEmpty()) {
                                Text(
                                    text = projection.projectedHonor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = "Current: ${
                                    if (projection.currentGwaUnits > 0.0) {
                                        String.format(Locale.US, "%.4f", projection.currentGwa)
                                    } else {
                                        "—"
                                    }
                                } (${formatNumberClean(projection.currentGwaUnits, 1)}u)",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "Planned: +${formatNumberClean(projection.plannedUnits, 1)}u",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "REQUIRED SEMESTRAL GWA (FOR HONORS)",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (projection.plannedUnits <= 0.0 || projection.targets.isEmpty()) {
                        Text(
                            text = "Add at least one planned course with positive units to calculate required semestral averages.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            projection.targets.forEach { target ->
                                TargetHonorTile(
                                    target = target,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "planner_controls", contentType = "planner_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PLANNED COURSES (${rows.size})",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = {
                            rows.clear()
                            rows.addAll(starterPlannedRows())
                            nextRowId = 4
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset planner",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }

                    Button(
                        onClick = {
                            val id = nextRowId++
                            rows.add(
                                PlannedCourseDraftRow(
                                    id = id,
                                    name = "Course $id",
                                    unitsText = "3",
                                    targetGrade = "1.50"
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Course", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (rows.isEmpty()) {
            item(key = "planner_empty", contentType = "planner_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No planned courses. Tap Add Course or Reset to start simulating.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            itemsIndexed(
                items = rows,
                key = { _, row -> row.id },
                contentType = { _, _ -> "planned_course_row" }
            ) { index, row ->
                PlannedCourseCard(
                    row = row,
                    onUpdate = { updated ->
                        val idx = rows.indexOfFirst { it.id == row.id }
                        if (idx >= 0) {
                            rows[idx] = updated
                        }
                    },
                    onRemove = {
                        val idx = rows.indexOfFirst { it.id == row.id }
                        if (idx >= 0) {
                            rows.removeAt(idx)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TargetHonorTile(
    target: GwaTargetRequirement,
    modifier: Modifier = Modifier
) {
    val shortHonor = when {
        target.honorLabel.contains("Summa", ignoreCase = true) -> "SUMMA"
        target.honorLabel.contains("Magna", ignoreCase = true) -> "MAGNA"
        target.honorLabel.contains("Cum Laude", ignoreCase = true) -> "CUM LAUDE"
        else -> target.honorLabel.uppercase()
    }
    val valueText = when (target.status) {
        TargetStatus.SECURED -> "SECURED ✓"
        TargetStatus.ACHIEVABLE -> String.format(Locale.US, "%.4f", target.neededSemestralGwa)
        TargetStatus.UNREACHABLE -> "—"
    }
    val accentColor = when (target.status) {
        TargetStatus.SECURED -> MaterialTheme.colorScheme.secondary
        TargetStatus.ACHIEVABLE -> MaterialTheme.colorScheme.onSurface
        TargetStatus.UNREACHABLE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
    }
    val borderColor = when (target.status) {
        TargetStatus.SECURED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        TargetStatus.ACHIEVABLE -> MaterialTheme.colorScheme.outline
        TargetStatus.UNREACHABLE -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }

    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = shortHonor,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = String.format(Locale.US, "≤ %.2f", target.targetGwa),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = valueText,
            fontSize = if (target.status == TargetStatus.SECURED) 10.sp else 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlannedCourseCard(
    row: PlannedCourseDraftRow,
    onUpdate: (PlannedCourseDraftRow) -> Unit,
    onRemove: () -> Unit
) {
    var gradeMenuExpanded by remember(row.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = row.name,
                    onValueChange = { onUpdate(row.copy(name = it)) },
                    label = { Text("Course", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove ${row.name}",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = row.unitsText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            onUpdate(row.copy(unitsText = filtered))
                        }
                    },
                    label = { Text("Units", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.width(82.dp)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QUICK_UNIT_OPTIONS.forEach { preset ->
                        val isSelected = row.unitsText.toDoubleOrNull() == preset.toDouble()
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onUpdate(row.copy(unitsText = preset)) }
                                .padding(horizontal = 9.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${preset}u",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Box {
                    OutlinedButton(
                        onClick = { gradeMenuExpanded = true },
                        border = BorderStroke(1.dp, gradeDisplayColor(row.targetGrade).copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = row.targetGrade,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            color = gradeDisplayColor(row.targetGrade)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select target grade",
                            tint = gradeDisplayColor(row.targetGrade),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = gradeMenuExpanded,
                        onDismissRequest = { gradeMenuExpanded = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        PLANNER_GRADE_OPTIONS.forEach { grade ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = grade,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = if (grade == row.targetGrade) FontWeight.Black else FontWeight.Normal,
                                        color = if (grade == row.targetGrade) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            gradeDisplayColor(grade)
                                        }
                                    )
                                },
                                onClick = {
                                    onUpdate(row.copy(targetGrade = grade))
                                    gradeMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
