package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GradeItemRow
import com.example.ui.components.GwaSparklineCard
import com.example.ui.components.formatNumberClean
import com.example.ui.dialogs.AddNewGradeDialog
import com.example.ui.dialogs.EditGradeDialog
import com.example.ui.dialogs.EditProfileDialog
import com.example.ui.dialogs.ViewAllGradesDialog
import com.example.ui.theme.WarningOrange
import com.example.viewmodel.IskolarZViewModel
import java.util.Locale

@Composable
fun DashboardTab(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    scrollState: ScrollState = rememberScrollState()
) {
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()
    val stats by viewModel.gwaStatsState.collectAsStateWithLifecycle()
    val semesterTrend by viewModel.semesterTrend.collectAsStateWithLifecycle()

    var isEditProfileDialogShown by remember { mutableStateOf(false) }
    var isAddGradeDialogShown by remember { mutableStateOf(false) }
    var isViewAllGradesDialogShown by remember { mutableStateOf(false) }
    var gradeToDelete by remember { mutableStateOf<GradeRecordEntity?>(null) }
    var gradeToEdit by remember { mutableStateOf<GradeRecordEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Welcome and Edit button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "IskolarZ Tracker",
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
                Text(
                    text = "Welcome, ${profile.nickname.uppercase()}!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { isEditProfileDialogShown = true },
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            ) {
                Icon(Icons.Default.Settings, contentDescription = "Edit Profile", tint = MaterialTheme.colorScheme.secondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // First Card: General Standing
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "CUMULATIVE GWA",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { viewModel.toggleGwaVisibility() },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (viewModel.isGwaVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle GWA Visibility",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (viewModel.isGwaVisible) {
                        if (stats.totalAcademicUnitsForGwa > 0.0) {
                            String.format(Locale.US, "%.4f", stats.overallGwa)
                        } else {
                            "0.0000"
                        }
                    } else {
                        "• • • •"
                    },
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.secondary
                )

                // Hide honor badge completely when GWA is masked so standing isn't leaked
                val honor = viewModel.getLatinHonor(stats.overallGwa, stats.academicUnitsEarned)
                if (viewModel.isGwaVisible && honor.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = honor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    if (stats.underloadedSemesters.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note: ${stats.underloadedSemesters.size} regular sem(s) < 15u (UP underload rule)",
                            fontSize = 10.sp,
                            color = WarningOrange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "BS Computer Science",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("PROGRAM", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            profile.track,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("TRACK", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (viewModel.isGwaVisible && semesterTrend.size >= 2) {
            GwaSparklineCard(trend = semesterTrend)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Second Card: Metric Overview
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CURRICULUM METRICS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                val targetInt = AcademicCalculator.TOTAL_ACADEMIC_UNITS_REQUIRED.toInt()
                val totalLabel = if (stats.failedUnits > 0.0) {
                    "$targetInt(+${formatNumberClean(stats.failedUnits, 1)})"
                } else {
                    "$targetInt"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Academic Units Target", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text(totalLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Academic Units Earned", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text("${formatNumberClean(stats.academicUnitsEarned, 1)} units", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Remaining Units", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text(
                        "${formatNumberClean(stats.remainingUnits, 1)} units",
                        fontWeight = FontWeight.Bold,
                        color = if (stats.remainingUnits > 0.0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary
                    )
                }
                if (stats.pendingUnits > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pending (INC / 4.00)", fontSize = 13.sp, color = WarningOrange)
                        Text(
                            "${formatNumberClean(stats.pendingUnits, 1)} units",
                            fontWeight = FontWeight.Bold,
                            color = WarningOrange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val progress = (stats.academicUnitsEarned / AcademicCalculator.TOTAL_ACADEMIC_UNITS_REQUIRED)
                    .toFloat()
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.outline
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PE: ${minOf(stats.peCompletedCount, AcademicCalculator.REQUIRED_PE_COUNT)}/${AcademicCalculator.REQUIRED_PE_COUNT}" +
                            if (stats.peCompletedCount > AcademicCalculator.REQUIRED_PE_COUNT) " (+${stats.peCompletedCount - AcademicCalculator.REQUIRED_PE_COUNT})" else "",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (stats.peCompletedCount >= AcademicCalculator.REQUIRED_PE_COUNT) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "NSTP: ${minOf(stats.nstpCompletedCount, AcademicCalculator.REQUIRED_NSTP_COUNT)}/${AcademicCalculator.REQUIRED_NSTP_COUNT}" +
                            if (stats.nstpCompletedCount > AcademicCalculator.REQUIRED_NSTP_COUNT) " (+${stats.nstpCompletedCount - AcademicCalculator.REQUIRED_NSTP_COUNT})" else "",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (stats.nstpCompletedCount >= AcademicCalculator.REQUIRED_NSTP_COUNT) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Recent Grades List Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT GRADES ADDED",
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )
            if (grades.isNotEmpty()) {
                Text(
                    text = "View All",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { isViewAllGradesDialogShown = true }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (grades.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.HourglassEmpty,
                        contentDescription = "Empty",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No grades added yet", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { isAddGradeDialogShown = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.testTag("add_grade_button")
                    ) {
                        Text("Add Your First Grade")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grades.take(3).forEach { grade ->
                    GradeItemRow(
                        gradeRecord = grade,
                        onEdit = { gradeToEdit = grade },
                        onDelete = { gradeToDelete = grade }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { isAddGradeDialogShown = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_grade_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Icon")
                Spacer(modifier = Modifier.width(8.dp))
                Text("ADD NEW GRADE", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (isEditProfileDialogShown) {
        EditProfileDialog(
            profile = profile,
            viewModel = viewModel,
            onDismiss = { isEditProfileDialogShown = false }
        )
    }

    if (isAddGradeDialogShown) {
        AddNewGradeDialog(
            viewModel = viewModel,
            profile = profile,
            onDismiss = { isAddGradeDialogShown = false }
        )
    }

    if (isViewAllGradesDialogShown) {
        ViewAllGradesDialog(
            viewModel = viewModel,
            profile = profile,
            onDismiss = { isViewAllGradesDialogShown = false }
        )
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
