package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.CourseInfo
import com.example.data.CurriculumData
import com.example.data.GradeRecordEntity
import com.example.data.UserProfileEntity
import com.example.domain.CourseClassifier
import com.example.domain.CurriculumMapper
import com.example.ui.components.formatNumberClean
import com.example.ui.dialogs.AddNewGradeDialog
import com.example.ui.dialogs.EditGradeDialog
import com.example.viewmodel.IskolarZViewModel

@Composable
fun CurriculumTab(
    viewModel: IskolarZViewModel,
    profile: UserProfileEntity,
    listState: LazyListState = rememberLazyListState()
) {
    val grades by viewModel.gradeRecords.collectAsStateWithLifecycle()
    val mappedCurriculum by viewModel.curriculumState.collectAsStateWithLifecycle()

    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    val filters = listOf("All Checklist", "GE courses", "PE courses", "NSTP courses")

    var searchQuery by remember { mutableStateOf("") }
    var selectedCourseForView by remember { mutableStateOf<CourseInfo?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }

    var courseToAddGrade by remember { mutableStateOf<CourseInfo?>(null) }
    var gradeToEdit by remember { mutableStateOf<GradeRecordEntity?>(null) }
    var expandedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    val allSearchableCourses = remember(profile.track) {
        CurriculumData.getAllSearchedCourses(profile.track)
    }

    val searchResults = remember(searchQuery, allSearchableCourses) {
        if (searchQuery.isBlank()) {
            emptyList()
        } else {
            allSearchableCourses.filter {
                it.code.contains(searchQuery, ignoreCase = true) ||
                    it.name.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val entityById = remember(grades) { grades.associateBy { it.id } }

    val filteredCurriculum = remember(mappedCurriculum, selectedFilterIndex) {
        when (selectedFilterIndex) {
            1 -> mappedCurriculum.filter { it.course.category == "GE" }
            2 -> mappedCurriculum.filter { it.course.category == "PE" }
            3 -> mappedCurriculum.filter { it.course.category == "NSTP" }
            else -> mappedCurriculum
        }
    }

    val groupedCurriculum = remember(filteredCurriculum) {
        filteredCurriculum.groupBy { item ->
            if (item.isExtra) {
                "EXTRA COMPLETED"
            } else {
                "YEAR ${item.course.year} • ${item.course.semester.uppercase()}"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "CURRICULUM CHECKLIST",
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp
        )
        Text(text = "Course Syllabus Tracker", fontWeight = FontWeight.Bold, fontSize = 22.sp)

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Based on the official BS Computer Science curriculum (effective AY 2018–2019), issued by the Department of Physical Sciences and Mathematics, College of Arts and Sciences, University of the Philippines Manila.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.primary,
            lineHeight = 14.sp,
            textAlign = TextAlign.Justify
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                isSearchFocused = true
            },
            placeholder = { Text("Search Course Code or Name...") },
            label = { Text("Search Course Code or Name...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("curriculum_search_field"),
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search icon")
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty() || selectedCourseForView != null) {
                    IconButton(onClick = {
                        searchQuery = ""
                        selectedCourseForView = null
                        isSearchFocused = false
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (isSearchFocused && searchResults.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 200.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                LazyColumn(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        items = searchResults,
                        key = { "search_${it.code}" },
                        contentType = { "search_result" }
                    ) { course ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedCourseForView = course
                                    searchQuery = course.code
                                    isSearchFocused = false
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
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
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        selectedCourseForView?.let { course ->
            val gradeRecordForCourse = remember(grades, course.code) {
                val targetCanonical = CourseClassifier.canonicalGeCode(course.code)
                grades.find {
                    CourseClassifier.canonicalGeCode(it.courseCode) == targetCanonical
                }
            }
            val isPassed = gradeRecordForCourse != null && viewModel.isPassedGrade(gradeRecordForCourse.grade)
            val statusText = when {
                isPassed -> "STATUS: TAKEN & COMPLETED"
                gradeRecordForCourse != null -> "STATUS: RECORDED (${gradeRecordForCourse.grade})"
                else -> "STATUS: NOT YET TAKEN"
            }
            val badgeLabel = remember(course, gradeRecordForCourse) {
                CurriculumMapper.resolveBadgeLabel(course, gradeRecordForCourse?.let {
                    com.example.domain.GradeEntry(
                        id = it.id,
                        courseCode = it.courseCode,
                        courseName = it.courseName,
                        units = it.units,
                        grade = it.grade,
                        academicYear = it.academicYear,
                        isPEorNSTP = it.isPEorNSTP,
                        isGE = it.isGE,
                        timestamp = it.timestamp
                    )
                })
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = 2.dp,
                    color = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = course.code,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                )
                                if (badgeLabel != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CourseBadge(badgeLabel)
                                }
                            }
                            Text(
                                text = course.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            text = "${formatNumberClean(course.units, 1)} units",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(10.dp))

                    CourseDetailsBlock(course = course)

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isPassed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (isPassed) Icons.Default.CheckCircle else Icons.Default.Info,
                                contentDescription = "Status",
                                tint = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = statusText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontFamily = FontFamily.Monospace
                                )
                                if (gradeRecordForCourse != null) {
                                    Text(
                                        text = "Grade: ${gradeRecordForCourse.grade} (${gradeRecordForCourse.academicYear})",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (gradeRecordForCourse != null) {
                                    gradeToEdit = gradeRecordForCourse
                                } else {
                                    courseToAddGrade = course
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = if (gradeRecordForCourse != null) Icons.Default.Edit else Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (gradeRecordForCourse != null) "Edit" else "Log",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Filter chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            filters.forEachIndexed { index, title ->
                val selected = selectedFilterIndex == index
                Card(
                    modifier = Modifier
                        .clickable { selectedFilterIndex = index }
                        .weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = title,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            groupedCurriculum.forEach { (semesterHeader, itemsList) ->
                item(
                    key = "hdr_$semesterHeader",
                    contentType = "header"
                ) {
                    Text(
                        text = semesterHeader,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                items(
                    items = itemsList,
                    key = { it.stableKey },
                    contentType = { "course_card" }
                ) { entry ->
                    val course = entry.course
                    val isPassed = entry.isPassed
                    val badgeLabel = entry.badgeLabel
                    val isExpanded = entry.stableKey in expandedKeys

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedKeys = if (isExpanded) {
                                    expandedKeys - entry.stableKey
                                } else {
                                    expandedKeys + entry.stableKey
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isPassed) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isPassed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "Status",
                                        tint = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = course.code,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (badgeLabel != null) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                CourseBadge(badgeLabel)
                                            }
                                            if (entry.matchedGrade != null) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = entry.matchedGrade.grade,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = if (isPassed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                                )
                                            }
                                        }
                                        Text(
                                            text = course.name,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Text(
                                    text = "${formatNumberClean(course.units, 1)}u",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(modifier = Modifier.padding(top = 12.dp)) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    CourseDetailsBlock(course = course)

                                    Spacer(modifier = Modifier.height(10.dp))
                                    val linkedEntity = entry.matchedGrade?.id?.let { entityById[it] }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (linkedEntity != null) {
                                                    gradeToEdit = linkedEntity
                                                } else {
                                                    courseToAddGrade = course
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
                                        ) {
                                            Icon(
                                                imageVector = if (linkedEntity != null) Icons.Default.Edit else Icons.Default.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (linkedEntity != null) "Edit Grade" else "Log Grade",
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

    if (courseToAddGrade != null) {
        AddNewGradeDialog(
            viewModel = viewModel,
            profile = profile,
            prefillCourse = courseToAddGrade,
            onDismiss = { courseToAddGrade = null }
        )
    }

    if (gradeToEdit != null) {
        EditGradeDialog(
            gradeRecord = gradeToEdit!!,
            viewModel = viewModel,
            profile = profile,
            onDismiss = { gradeToEdit = null }
        )
    }
}

@Composable
private fun CourseBadge(label: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun CourseDetailsBlock(course: CourseInfo) {
    Text(
        text = "COURSE DESCRIPTION",
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.secondary
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = course.description,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
        textAlign = TextAlign.Justify
    )

    Spacer(modifier = Modifier.height(10.dp))

    Text(
        text = "PREREQUISITES",
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.secondary
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = course.prerequisites,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    )

    Spacer(modifier = Modifier.height(10.dp))

    Text(
        text = "POSTREQUISITES",
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.secondary
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
        text = course.postrequisites,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    )
}
