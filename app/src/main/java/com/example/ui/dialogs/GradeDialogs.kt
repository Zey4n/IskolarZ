package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CourseInfo
import com.example.data.CurriculumData
import com.example.data.GradeRecordEntity
import com.example.data.UserProfileEntity
import com.example.domain.AcademicCalculator
import com.example.domain.CourseClassifier
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.GradeItemRow
import com.example.ui.components.formatNumberClean
import com.example.viewmodel.IskolarZViewModel

@Composable
fun AddNewGradeDialog(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    prefillCourse: CourseInfo? = null,
    prefillGrade: String? = null,
    prefillDraftName: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()

    val initialCourseCode = prefillCourse?.code
        ?: prefillDraftName?.takeIf { it.isNotBlank() }
        ?: ""
    val initialGrade = if (prefillGrade != null && prefillGrade in AcademicCalculator.VALID_GRADES) {
        prefillGrade
    } else {
        "1.00"
    }

    var courseCodeInput by remember(prefillCourse, prefillDraftName) { mutableStateOf(initialCourseCode) }
    var courseNameInput by remember(prefillCourse, prefillDraftName) { mutableStateOf(prefillCourse?.name ?: "") }
    var unitsInput by remember(prefillCourse, prefillDraftName) {
        mutableStateOf(
            when {
                prefillCourse != null -> formatNumberClean(prefillCourse.units, 1)
                !prefillDraftName.isNullOrBlank() && CourseClassifier.isPeCourse(prefillDraftName) -> "2.0"
                !prefillDraftName.isNullOrBlank() && CourseClassifier.isNstpCourse(prefillDraftName) -> "3.0"
                else -> "3.0"
            }
        )
    }
    var isPEorNSTPInput by remember(prefillCourse, prefillDraftName) {
        mutableStateOf(
            when {
                prefillCourse != null -> prefillCourse.category == "PE" || prefillCourse.category == "NSTP"
                !prefillDraftName.isNullOrBlank() -> CourseClassifier.isPeOrNstpCourse(prefillDraftName)
                else -> false
            }
        )
    }
    var isGEInput by remember(prefillCourse, prefillDraftName) {
        mutableStateOf(
            when {
                prefillCourse != null -> prefillCourse.category == "GE"
                !prefillDraftName.isNullOrBlank() && !CourseClassifier.isPeOrNstpCourse(prefillDraftName) ->
                    CourseClassifier.isGeCourse(prefillDraftName, CurriculumData.ALL_GE_CODES)
                else -> false
            }
        )
    }

    var selectedGrade by remember(prefillGrade) { mutableStateOf(initialGrade) }
    val semesters = remember(profile, viewModel.maxYearEnd, grades) {
        viewModel.getAvailableSemesters(profile)
    }
    var selectedSemester by remember(profile) {
        mutableStateOf(viewModel.getDefaultSemesterForNewGrade(profile))
    }

    var isGradeDropdownExpanded by remember { mutableStateOf(false) }
    var isSemDropdownExpanded by remember { mutableStateOf(false) }

    var searchQuery by remember(prefillCourse, prefillDraftName) { mutableStateOf(initialCourseCode) }

    val passedSubjectCodes = remember(grades) {
        grades.filter { viewModel.isPassedGrade(it.grade) }
            .map { CourseClassifier.normalizeCode(it.courseCode) }
            .toSet()
    }

    val allMasterCourses = remember(profile.track) {
        CurriculumData.getAllSearchedCourses(profile.track)
    }

    val searchResults = remember(searchQuery, allMasterCourses, passedSubjectCodes) {
        if (searchQuery.isBlank()) {
            allMasterCourses.filter { !passedSubjectCodes.contains(CourseClassifier.normalizeCode(it.code)) }.take(5)
        } else {
            allMasterCourses.filter {
                (it.code.contains(searchQuery, ignoreCase = true) ||
                    it.name.contains(searchQuery, ignoreCase = true)) &&
                    !passedSubjectCodes.contains(CourseClassifier.normalizeCode(it.code))
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        ) {
            LazyColumn(
                modifier = Modifier
                    .imePadding()
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                item(key = "dialog_header", contentType = "dialog_header") {
                    Text(
                        text = "ADD GRADE RECORD",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Search Course (Type Code or Name)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("e.g. CMSC 11") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (searchResults.isNotEmpty()) {
                    item(key = "suggestions_header", contentType = "suggestions_header") {
                        Text(
                            "Curriculum Suggestions (Click to Auto-fill):",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    items(
                        items = searchResults.take(4),
                        key = { "suggest_${it.code}" },
                        contentType = { "course_suggestion" }
                    ) { course ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clickable {
                                    courseCodeInput = course.code
                                    courseNameInput = course.name
                                    unitsInput = formatNumberClean(course.units, 1)
                                    isPEorNSTPInput = course.category == "PE" || course.category == "NSTP"
                                    isGEInput = course.category == "GE"
                                    searchQuery = course.code
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(course.code, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(course.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    "${formatNumberClean(course.units, 1)} units",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                item(key = "grade_form", contentType = "grade_form") {
                    Spacer(modifier = Modifier.height(16.dp))

                    val matchedCourse = remember(courseCodeInput, allMasterCourses) {
                        allMasterCourses.find {
                            it.code.trim().equals(courseCodeInput.trim(), ignoreCase = true)
                        }
                    }
                    val isElectiveSlot = courseCodeInput.trim().equals("CMSC Elective 1", ignoreCase = true) ||
                        courseCodeInput.trim().equals("CMSC Elective 2", ignoreCase = true)
                    val isLockedCourse = matchedCourse != null &&
                        !isElectiveSlot &&
                        matchedCourse.category != "PE" &&
                        matchedCourse.category != "NSTP"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Selected Course Details",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (courseCodeInput.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    courseCodeInput = ""
                                    courseNameInput = ""
                                    unitsInput = "3.0"
                                    isPEorNSTPInput = false
                                    isGEInput = false
                                    searchQuery = ""
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Clear Selection", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = courseCodeInput,
                        onValueChange = {
                            courseCodeInput = it
                            val isPe = CourseClassifier.isPeCourse(it)
                            val isNstp = CourseClassifier.isNstpCourse(it)
                            val isGe = CourseClassifier.isGeCourse(it, CurriculumData.ALL_GE_CODES)
                            if (isPe || isNstp) {
                                isPEorNSTPInput = true
                                isGEInput = false
                                unitsInput = if (isPe) "2.0" else "3.0"
                            } else if (isGe) {
                                isPEorNSTPInput = false
                                isGEInput = true
                            }
                        },
                        label = { Text("Course Code") },
                        singleLine = true,
                        enabled = !isLockedCourse,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = courseNameInput,
                        onValueChange = { courseNameInput = it },
                        label = { Text("Course Name") },
                        enabled = !isLockedCourse,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = unitsInput,
                        onValueChange = { unitsInput = it },
                        label = { Text("Units") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        enabled = !isLockedCourse,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLockedCourse) {
                                isPEorNSTPInput = !isPEorNSTPInput
                                if (isPEorNSTPInput) {
                                    isGEInput = false
                                    if (!CourseClassifier.isNstpCourse(courseCodeInput)) {
                                        unitsInput = "2.0"
                                    }
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isPEorNSTPInput,
                            enabled = !isLockedCourse,
                            onCheckedChange = {
                                isPEorNSTPInput = it
                                if (it) {
                                    isGEInput = false
                                    if (!CourseClassifier.isNstpCourse(courseCodeInput)) {
                                        unitsInput = "2.0"
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Non-academic subject (PE / NSTP)", fontSize = 13.sp)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isLockedCourse) {
                                isGEInput = !isGEInput
                                if (isGEInput) {
                                    isPEorNSTPInput = false
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isGEInput,
                            enabled = !isLockedCourse,
                            onCheckedChange = {
                                isGEInput = it
                                if (it) {
                                    isPEorNSTPInput = false
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("This is a GE subject", fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Select Grade", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { isGradeDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(selectedGrade, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown")
                        }
                        DropdownMenu(
                            expanded = isGradeDropdownExpanded,
                            onDismissRequest = { isGradeDropdownExpanded = false }
                        ) {
                            AcademicCalculator.VALID_GRADES.forEach { gr ->
                                DropdownMenuItem(
                                    text = { Text(gr) },
                                    onClick = {
                                        selectedGrade = gr
                                        isGradeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Academic Year & Semester Taken", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { isSemDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                selectedSemester,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown")
                        }
                        DropdownMenu(
                            expanded = isSemDropdownExpanded,
                            onDismissRequest = { isSemDropdownExpanded = false }
                        ) {
                            semesters.forEach { sem ->
                                DropdownMenuItem(
                                    text = { Text(sem) },
                                    onClick = {
                                        selectedSemester = sem
                                        isSemDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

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
                                val dUnits = unitsInput.toDoubleOrNull()
                                if (courseCodeInput.trim().isBlank() || courseNameInput.trim().isBlank() || dUnits == null || !dUnits.isFinite() || dUnits <= 0.0) {
                                    Toast.makeText(context, "Please fill out all fields correctly", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.addGrade(
                                        courseCode = courseCodeInput.trim(),
                                        courseName = courseNameInput.trim(),
                                        units = dUnits,
                                        grade = selectedGrade,
                                        academicYear = selectedSemester,
                                        isPEorNSTP = isPEorNSTPInput,
                                        isGE = isGEInput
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
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditGradeDialog(
    gradeRecord: GradeRecordEntity,
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()

    var courseCodeInput by remember(gradeRecord.id) { mutableStateOf(gradeRecord.courseCode) }
    var courseNameInput by remember(gradeRecord.id) { mutableStateOf(gradeRecord.courseName) }
    var unitsInput by remember(gradeRecord.id) { mutableStateOf(formatNumberClean(gradeRecord.units, 1)) }
    var isPEorNSTPInput by remember(gradeRecord.id) { mutableStateOf(gradeRecord.isPEorNSTP) }
    var isGEInput by remember(gradeRecord.id) { mutableStateOf(gradeRecord.isGE) }

    var selectedGrade by remember(gradeRecord.id) { mutableStateOf(gradeRecord.grade) }
    val semesters = remember(profile, viewModel.maxYearEnd, grades, gradeRecord.academicYear) {
        val base = viewModel.getAvailableSemesters(profile)
        val cleaned = AcademicCalculator.cleanSemesterName(gradeRecord.academicYear)
        if (cleaned.isNotEmpty() && base.none { AcademicCalculator.cleanSemesterName(it) == cleaned }) {
            listOf(cleaned) + base
        } else {
            base
        }
    }
    var selectedSemester by remember(gradeRecord.id) {
        mutableStateOf(
            if (gradeRecord.academicYear.contains(" - START")) {
                gradeRecord.academicYear
            } else {
                semesters.find {
                    it == gradeRecord.academicYear ||
                        it.replace(" - START", "") == gradeRecord.academicYear
                } ?: gradeRecord.academicYear
            }
        )
    }

    var isGradeDropdownExpanded by remember { mutableStateOf(false) }
    var isSemDropdownExpanded by remember { mutableStateOf(false) }
    val allMasterCourses = remember(profile.track) {
        CurriculumData.getAllSearchedCourses(profile.track)
    }
    val scrollState = rememberScrollState()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(scrollState)
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EDIT GRADE RECORD",
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 16.sp
                    )
                    if (courseCodeInput.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                courseCodeInput = ""
                                courseNameInput = ""
                                unitsInput = "3.0"
                                isPEorNSTPInput = false
                                isGEInput = false
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                val matchedCourse = remember(courseCodeInput, allMasterCourses) {
                    allMasterCourses.find {
                        it.code.trim().equals(courseCodeInput.trim(), ignoreCase = true)
                    }
                }
                val isElectiveSlot = courseCodeInput.trim().equals("CMSC Elective 1", ignoreCase = true) ||
                    courseCodeInput.trim().equals("CMSC Elective 2", ignoreCase = true)
                val isLockedCourse = matchedCourse != null &&
                    !isElectiveSlot &&
                    matchedCourse.category != "PE" &&
                    matchedCourse.category != "NSTP"

                OutlinedTextField(
                    value = courseCodeInput,
                    onValueChange = {
                        courseCodeInput = it
                        val isPe = CourseClassifier.isPeCourse(it)
                        val isNstp = CourseClassifier.isNstpCourse(it)
                        val isGe = CourseClassifier.isGeCourse(it, CurriculumData.ALL_GE_CODES)
                        if (isPe || isNstp) {
                            isPEorNSTPInput = true
                            isGEInput = false
                            unitsInput = if (isPe) "2.0" else "3.0"
                        } else if (isGe) {
                            isPEorNSTPInput = false
                            isGEInput = true
                        }
                    },
                    label = { Text("Course Code") },
                    singleLine = true,
                    enabled = !isLockedCourse,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = courseNameInput,
                    onValueChange = { courseNameInput = it },
                    label = { Text("Course Name") },
                    enabled = !isLockedCourse,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = unitsInput,
                    onValueChange = { unitsInput = it },
                    label = { Text("Units") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    enabled = !isLockedCourse,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLockedCourse) {
                            isPEorNSTPInput = !isPEorNSTPInput
                            if (isPEorNSTPInput) {
                                isGEInput = false
                                if (!CourseClassifier.isNstpCourse(courseCodeInput)) {
                                    unitsInput = "2.0"
                                }
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPEorNSTPInput,
                        enabled = !isLockedCourse,
                        onCheckedChange = {
                            isPEorNSTPInput = it
                            if (it) {
                                isGEInput = false
                                if (!CourseClassifier.isNstpCourse(courseCodeInput)) {
                                    unitsInput = "2.0"
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Non-academic subject (PE / NSTP)", fontSize = 13.sp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLockedCourse) {
                            isGEInput = !isGEInput
                            if (isGEInput) {
                                isPEorNSTPInput = false
                            }
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isGEInput,
                        enabled = !isLockedCourse,
                        onCheckedChange = {
                            isGEInput = it
                            if (it) {
                                isPEorNSTPInput = false
                            }
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("This is a GE subject", fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text("Select Grade", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { isGradeDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(selectedGrade, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown")
                    }
                    DropdownMenu(
                        expanded = isGradeDropdownExpanded,
                        onDismissRequest = { isGradeDropdownExpanded = false }
                    ) {
                        AcademicCalculator.VALID_GRADES.forEach { gr ->
                            DropdownMenuItem(
                                text = { Text(gr) },
                                onClick = {
                                    selectedGrade = gr
                                    isGradeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("Academic Year & Semester Taken", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { isSemDropdownExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            selectedSemester,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "dropdown")
                    }
                    DropdownMenu(
                        expanded = isSemDropdownExpanded,
                        onDismissRequest = { isSemDropdownExpanded = false }
                    ) {
                        semesters.forEach { sem ->
                            DropdownMenuItem(
                                text = { Text(sem) },
                                onClick = {
                                    selectedSemester = sem
                                    isSemDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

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
                            val dUnits = unitsInput.toDoubleOrNull()
                            if (courseCodeInput.trim().isBlank() || courseNameInput.trim().isBlank() || dUnits == null || !dUnits.isFinite() || dUnits <= 0.0) {
                                Toast.makeText(context, "Please fill out all fields correctly", Toast.LENGTH_SHORT).show()
                            } else {
                                val updated = gradeRecord.copy(
                                    courseCode = courseCodeInput.trim(),
                                    courseName = courseNameInput.trim(),
                                    units = dUnits,
                                    grade = selectedGrade,
                                    academicYear = selectedSemester.replace(" - START", ""),
                                    isPEorNSTP = isPEorNSTPInput,
                                    isGE = isGEInput
                                )
                                viewModel.updateGradeRecord(updated)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Update", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ViewAllGradesDialog(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    onDismiss: () -> Unit
) {
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()

    var gradeToDelete by remember { mutableStateOf<GradeRecordEntity?>(null) }
    var gradeToEdit by remember { mutableStateOf<GradeRecordEntity?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ALL RECORDED GRADES",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = grades,
                        key = { it.id },
                        contentType = { "grade_row" }
                    ) { grade ->
                        GradeItemRow(
                            gradeRecord = grade,
                            onEdit = { gradeToEdit = grade },
                            onDelete = { gradeToDelete = grade }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close")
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
