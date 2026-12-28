package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.Feed
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GradeRecordEntity
import com.example.data.UserProfileEntity
import com.example.domain.AcademicCalculator
import com.example.domain.SemesterSummary
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.formatNumberClean
import com.example.ui.components.gradeDisplayColor
import com.example.ui.components.textSecondary
import com.example.ui.dialogs.EditGradeDialog
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.IskolarZViewModel
import java.util.Locale

@Composable
fun GradesTab(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    listState: LazyListState = rememberLazyListState()
) {
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()
    val semestersWithGrades by viewModel.sortedSemestersWithGrades.collectAsStateWithLifecycle()
    val semesterSummaries by viewModel.semesterSummaries.collectAsStateWithLifecycle()
    val approvedUnderloadSemesters by viewModel.approvedUnderloadSemesters.collectAsStateWithLifecycle()

    if (semestersWithGrades.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Icon(
                    Icons.AutoMirrored.Filled.Feed,
                    contentDescription = "History",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text("No Semester Record Found", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Please add subject grades from the Dashboard tab to view your semestral summaries here.",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    var selectedSemester by remember { mutableStateOf(semestersWithGrades.first()) }
    LaunchedEffect(semestersWithGrades) {
        if (!semestersWithGrades.contains(selectedSemester) && semestersWithGrades.isNotEmpty()) {
            selectedSemester = semestersWithGrades.first()
        }
    }

    var isDropdownExpanded by remember { mutableStateOf(false) }
    var gradeToEdit by remember { mutableStateOf<GradeRecordEntity?>(null) }
    var gradeToDelete by remember { mutableStateOf<GradeRecordEntity?>(null) }

    val cleanSelectedSemester = AcademicCalculator.cleanSemesterName(selectedSemester)
    val summary = semesterSummaries[selectedSemester]
        ?: semesterSummaries[cleanSelectedSemester]
        ?: SemesterSummary(
            semesterName = cleanSelectedSemester,
            sortedGrades = emptyList(),
            semGwa = 0.0,
            gwaUnits = 0.0,
            academicUnitsTaken = 0.0,
            peNstpUnits = 0.0,
            hasPendingOrFailed = false,
            standing = "",
            standingNote = ""
        )
    val isUnderloaded = AcademicCalculator.isRegularSemester(selectedSemester) &&
        summary.academicUnitsTaken > 0.0 &&
        summary.academicUnitsTaken < AcademicCalculator.MIN_REGULAR_LOAD_UNITS - 1e-9
    val isApprovedUnderload = selectedSemester in approvedUnderloadSemesters ||
        cleanSelectedSemester in approvedUnderloadSemesters

    val entityById = remember(grades) {
        grades.associateBy { it.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "SEMESTRAL LEDGER",
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp
        )
        Text(text = "Semestral Breakdown", fontWeight = FontWeight.Bold, fontSize = 22.sp)

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "ACADEMIC PERIOD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { isDropdownExpanded = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "Academic Selector",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = selectedSemester,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "dropdown arrow",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { isDropdownExpanded = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        semestersWithGrades.forEach { sem ->
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.School,
                                            contentDescription = null,
                                            tint = if (sem == selectedSemester) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = sem,
                                            fontWeight = if (sem == selectedSemester) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sem == selectedSemester) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                onClick = {
                                    selectedSemester = sem
                                    isDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(
                            text = "STUDENT STANDING & STATUS",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (summary.standing.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🎖️ ${summary.standing}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = summary.standingNote.ifEmpty { "Regular Academic Standing" },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = when {
                                        summary.standingNote.startsWith("Approved") -> MaterialTheme.colorScheme.secondary
                                        summary.standingNote.startsWith("Needs") ||
                                            summary.standingNote.startsWith("Pending") -> WarningOrange
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (summary.gwaUnits > 0.0) {
                                String.format(Locale.US, "%.4f", summary.semGwa)
                            } else {
                                "N/A"
                            },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.secondary,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "SEMESTRAL GWA",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (isUnderloaded) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .background(
                                color = if (isApprovedUnderload) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(999.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isApprovedUnderload) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outline
                                },
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { viewModel.toggleApprovedUnderload(selectedSemester) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isApprovedUnderload) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = if (isApprovedUnderload) {
                                "Approved underload"
                            } else {
                                "Mark as approved underload"
                            },
                            tint = if (isApprovedUnderload) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Approved Underload / Graduating Sem",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isApprovedUnderload) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        .padding(8.dp)
                ) {
                    Text("Subject", Modifier.weight(1.7f), fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("Units", Modifier.weight(0.55f), fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
                    Text("Grade", Modifier.weight(0.65f), fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.End)
                    Spacer(modifier = Modifier.width(56.dp))
                }

                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = summary.sortedGrades,
                        key = { it.id },
                        contentType = { "grade_row" }
                    ) { gr ->
                        val entity = entityById[gr.id]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.7f)) {
                                Text(
                                    text = gr.courseCode,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (gr.isPEorNSTP) MaterialTheme.colorScheme.textSecondary() else MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    gr.courseName,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (gr.isPEorNSTP) "(${formatNumberClean(gr.units, 1)})" else formatNumberClean(gr.units, 1),
                                modifier = Modifier.weight(0.55f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (gr.isPEorNSTP) "(${gr.grade})" else gr.grade,
                                modifier = Modifier.weight(0.65f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                textAlign = TextAlign.End,
                                color = gradeDisplayColor(gr.grade)
                            )
                            Row(
                                modifier = Modifier.width(56.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { if (entity != null) gradeToEdit = entity },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit ${gr.courseCode}",
                                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { if (entity != null) gradeToDelete = entity },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete ${gr.courseCode}",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val acadTotalStr = formatNumberClean(summary.academicUnitsTaken, 1)
                    val unitsText = if (summary.peNstpUnits > 0.0) {
                        "$acadTotalStr(${formatNumberClean(summary.peNstpUnits, 1)})"
                    } else {
                        acadTotalStr
                    }
                    Text(
                        "Units Taken: $unitsText",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )

                    Text(
                        text = if (summary.gwaUnits > 0.0) {
                            "GWA: " + String.format(Locale.US, "%.4f", summary.semGwa)
                        } else {
                            "GWA: N/A"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }

    gradeToEdit?.let { record ->
        EditGradeDialog(
            gradeRecord = record,
            viewModel = viewModel,
            profile = profile,
            onDismiss = { gradeToEdit = null }
        )
    }

    gradeToDelete?.let { record ->
        ConfirmDeleteDialog(
            message = "Are you sure you want to delete this grade record: ${record.courseCode}?\n\nThis will permanently remove the record and cannot be undone.",
            onConfirm = {
                viewModel.deleteGrade(record)
                gradeToDelete = null
            },
            onDismiss = { gradeToDelete = null }
        )
    }
}
