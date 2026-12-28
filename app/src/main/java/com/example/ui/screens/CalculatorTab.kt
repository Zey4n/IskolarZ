package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CalculatorDraftEntity
import com.example.data.CourseInfo
import com.example.data.CurriculumData
import com.example.data.UserProfileEntity
import com.example.domain.AcademicCalculator
import com.example.domain.TargetStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GwaWhatIfPlanner
import com.example.ui.components.formatNumberClean
import com.example.ui.dialogs.AddNewGradeDialog
import com.example.ui.dialogs.CalculatorDraftEditDialog
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.IskolarZViewModel
import java.util.Locale

private data class LogDraftRequest(
    val matchedCourse: CourseInfo?,
    val draftName: String,
    val grade: String
)

private val QUICK_TARGET_GRADES = setOf("1.00", "1.25", "1.75", "3.00")

@Composable
fun CalculatorTab(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    listState: LazyListState = rememberLazyListState()
) {
    val evaluatedDrafts by viewModel.evaluatedDrafts.collectAsStateWithLifecycle()
    val gwaStats by viewModel.gwaStatsState.collectAsStateWithLifecycle()

    var selectedMode by rememberSaveable { mutableIntStateOf(0) }
    var isEditDraftDialogShown by remember { mutableStateOf(false) }
    var activeDraftToEdit by remember { mutableStateOf<CalculatorDraftEntity?>(null) }
    var draftToDelete by remember { mutableStateOf<CalculatorDraftEntity?>(null) }
    var logDraftRequest by remember { mutableStateOf<LogDraftRequest?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Sleek 2-pill mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(999.dp)
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Course Scores", "GWA Planner").forEachIndexed { index, label ->
                val isSelected = selectedMode == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { selectedMode = index }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (selectedMode == 1) {
            Text(
                text = "GWA PLANNER",
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp
            )
            Text(
                text = "What-If Projections",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Simulate upcoming course loads and see the semestral average needed to reach or hold Latin honors.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            GwaWhatIfPlanner(
                stats = gwaStats,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "SCORE CALCULATOR",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp
                    )
                    Text(text = "Weighted Scratchpad", fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        activeDraftToEdit = null
                        isEditDraftDialogShown = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.Black
                    )
                ) {
                    Text("+ New Draft", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Log raw quiz/exam scores, percentages, or weighted points with custom UP grade cutoffs and target score projections.",
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (evaluatedDrafts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Calculate,
                            contentDescription = "Calc",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No calculation drafts saved yet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Create templates for courses with Quizzes, Exams, and Labs to track raw scores and see what you need to hit your target grade.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                activeDraftToEdit = null
                                isEditDraftDialogShown = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("Add New Scratchpad Template")
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = evaluatedDrafts,
                        key = { it.entity.id },
                        contentType = { "draft_card" }
                    ) { evaluated ->
                        val draft = evaluated.entity
                        val evaluation = evaluated.evaluation

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeDraftToEdit = draft
                                isEditDraftDialogShown = true
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = "Draft Icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = draft.draftName.uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 15.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { draftToDelete = draft },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Draft",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                evaluation.requirementEvals.forEach { reqEval ->
                                    val req = reqEval.requirement
                                    val weightText = formatNumberClean(req.weightPercentage, 1)
                                    val earnedText = formatNumberClean(reqEval.weightedContribution, 1)
                                    val fraction = if (reqEval.isGraded && req.weightPercentage > 0.0) {
                                        (reqEval.weightedContribution / req.weightPercentage).toFloat().coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = req.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                            modifier = Modifier.weight(1.2f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(1.8f)
                                                .height(6.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                                    RoundedCornerShape(3.dp)
                                                )
                                        ) {
                                            if (fraction > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(fraction)
                                                        .background(
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                            RoundedCornerShape(3.dp)
                                                        )
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Text(
                                            text = if (reqEval.isGraded) "$earnedText/$weightText" else "—/$weightText",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (reqEval.isGraded) MaterialTheme.colorScheme.onSurface else WarningOrange,
                                            modifier = Modifier.weight(0.95f),
                                            textAlign = TextAlign.End,
                                            fontFamily = FontFamily.Monospace
                                        )

                                        Text(
                                            text = if (reqEval.isGraded) {
                                                "(${String.format(Locale.US, "%.0f", reqEval.componentPercent)}%)"
                                            } else {
                                                "(—)"
                                            },
                                            fontSize = 10.sp,
                                            color = if (reqEval.isGraded) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.width(44.dp),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            Spacer(modifier = Modifier.height(10.dp))

                            val hasRemaining = evaluation.remainingWeight > 0.01
                            val estGrade = if (hasRemaining) evaluation.currentUpGrade else evaluation.overallUpGrade
                            val canLogGrade = evaluation.gradedWeight > 0.0 && estGrade in AcademicCalculator.VALID_GRADES
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (hasRemaining) "Standing: " else "Weighted Score: ",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                        Text(
                                            text = if (hasRemaining) {
                                                if (evaluation.gradedWeight > 0.0) {
                                                    "${String.format(Locale.US, "%.2f", evaluation.currentStandingPercent)}%"
                                                } else {
                                                    "—"
                                                }
                                            } else {
                                                "${String.format(Locale.US, "%.2f", evaluation.overallPercent)}%"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (hasRemaining) {
                                        Text(
                                            text = "${formatNumberClean(evaluation.remainingWeight, 1)}% remaining • Secured: ${String.format(Locale.US, "%.1f", evaluation.overallPercent)}%",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier
                                        .background(
                                            MaterialTheme.colorScheme.secondary,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = estGrade,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = if (hasRemaining) "STANDING" else "EST. GRADE",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            if (hasRemaining && evaluation.targetsNeeded.isNotEmpty()) {
                                val quickTargets = evaluation.targetsNeeded.filter {
                                    it.targetGrade in QUICK_TARGET_GRADES
                                }
                                if (quickTargets.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        quickTargets.forEach { target ->
                                            val label = when (target.status) {
                                                TargetStatus.SECURED -> "${target.targetGrade}: ✓"
                                                TargetStatus.ACHIEVABLE -> "${target.targetGrade}: ${String.format(Locale.US, "%.0f", target.neededPercent ?: 0.0)}%"
                                                TargetStatus.UNREACHABLE -> "${target.targetGrade}: —"
                                            }
                                            Text(
                                                text = label,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = when (target.status) {
                                                    TargetStatus.SECURED -> MaterialTheme.colorScheme.secondary
                                                    TargetStatus.ACHIEVABLE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                                                    TargetStatus.UNREACHABLE -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                                },
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                        RoundedCornerShape(4.dp)
                                                    )
                                                    .padding(vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (canLogGrade) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val matched = CurriculumData.findCourseByCode(draft.draftName, profile.track)
                                            logDraftRequest = LogDraftRequest(
                                                matchedCourse = matched,
                                                draftName = draft.draftName,
                                                grade = estGrade
                                            )
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Log Grade",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary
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
    }

    if (isEditDraftDialogShown) {
        CalculatorDraftEditDialog(
            draft = activeDraftToEdit,
            viewModel = viewModel,
            onDismiss = {
                isEditDraftDialogShown = false
                activeDraftToEdit = null
            }
        )
    }

    logDraftRequest?.let { req ->
        AddNewGradeDialog(
            viewModel = viewModel,
            profile = profile,
            prefillCourse = req.matchedCourse,
            prefillGrade = req.grade,
            prefillDraftName = if (req.matchedCourse == null) req.draftName else null,
            onDismiss = { logDraftRequest = null }
        )
    }

    draftToDelete?.let { draft ->
        ConfirmDeleteDialog(
            title = "DELETE DRAFT",
            message = "Delete calculator draft \"${draft.draftName}\"?\n\nThis cannot be undone.",
            onConfirm = {
                viewModel.deleteCalculatorDraft(draft)
                draftToDelete = null
            },
            onDismiss = { draftToDelete = null }
        )
    }
}
