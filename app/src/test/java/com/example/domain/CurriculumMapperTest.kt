package com.example.domain

import com.example.data.CurriculumData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurriculumMapperTest {

    @Test
    fun `dynamic postrequisites include electives and no duplicates`() {
        val cmsc123Post = CurriculumData.getPostrequisites("CMSC 123")
        assertTrue(cmsc123Post.contains("CMSC 124"))
        assertTrue(cmsc123Post.contains("CMSC 170"))
        assertTrue(cmsc123Post.contains("CMSC 143"))

        val stat121Post = CurriculumData.getPostrequisites("Stat 121")
        val tokens = stat121Post.split(",").map { it.trim() }
        assertEquals(tokens.size, tokens.distinctBy { it.uppercase() }.size)
        assertTrue(tokens.any { it.equals("Stat Comp 181.1", ignoreCase = true) })
    }

    @Test
    fun `actual elective code fills CMSC Elective slot and track course does not double count`() {
        val grades = listOf(
            GradeEntry(1, "Stat Comp 181.1", "Linear Models I", 3.0, "1.50", "AY 2025-2026 Second Semester", false, timestamp = 100),
            GradeEntry(2, "CMSC 170", "Intro to AI", 3.0, "1.25", "AY 2026-2027 First Semester", false, timestamp = 200)
        )

        // In Statistical Computing, Stat Comp 181.1 is a required track subject, so only CMSC 170 fills Elective 1
        val scMapped = CurriculumMapper.mapCurriculum("Statistical Computing", grades)
        val scReq = scMapped.first { it.course.code.equals("Stat Comp 181.1", ignoreCase = true) }
        assertTrue(scReq.isPassed)
        assertEquals(null, scReq.badgeLabel) // Must NOT be badged ELECTIVE on SC track
        val scElec1 = scMapped.first { it.stableKey.startsWith("slot_CMSC Elective 1") }
        assertTrue(scElec1.isPassed)
        assertEquals("CMSC 170", scElec1.course.code)
        val scElec2 = scMapped.first { it.stableKey.startsWith("slot_CMSC Elective 2") }
        assertFalse(scElec2.isPassed)

        // In Health Informatics, Stat Comp 181.1 is NOT required, so it fills Elective 1 and CMSC 170 fills Elective 2
        val hiMapped = CurriculumMapper.mapCurriculum("Health Informatics", grades)
        val hiElec1 = hiMapped.first { it.stableKey.startsWith("slot_CMSC Elective 1") }
        val hiElec2 = hiMapped.first { it.stableKey.startsWith("slot_CMSC Elective 2") }
        assertEquals("Stat Comp 181.1", hiElec1.course.code)
        assertEquals("ELECTIVE", hiElec1.badgeLabel)
        assertEquals("CMSC 170", hiElec2.course.code)
    }

    @Test
    fun `duplicate passed electives are preserved and stable keys remain unique`() {
        val grades = listOf(
            GradeEntry(0, "CMSC 170", "AI", 3.0, "2.00", "AY 2025-2026 First Semester", false, timestamp = 1),
            GradeEntry(0, "CMSC 170", "AI", 3.0, "1.25", "AY 2025-2026 Second Semester", false, timestamp = 2),
            GradeEntry(0, "CMSC 170", "AI", 3.0, "1.00", "AY 2026-2027 First Semester", false, timestamp = 3)
        )
        val mapped = CurriculumMapper.mapCurriculum("Health Informatics", grades)
        val cmsc170Items = mapped.filter { it.course.code == "CMSC 170" }
        assertEquals(3, cmsc170Items.size)
        assertEquals(mapped.size, mapped.map { it.stableKey }.distinct().size)
    }

    @Test
    fun `extra GEs beyond 8 are preserved as extra completed items`() {
        val geCodes = listOf(
            "Wika 1", "Comm 10", "Kas 1", "Ethics 1", "STS", "Math 10",
            "PhilArts 1", "SAS 1", "Arts 1"
        )
        val grades = geCodes.mapIndexed { idx, code ->
            GradeEntry(idx + 1, code, code, 3.0, "1.25", "AY 2024-2025 First Semester", false, isGE = true, timestamp = idx.toLong())
        }
        val mapped = CurriculumMapper.mapCurriculum("Health Informatics", grades)
        val extras = mapped.filter { it.isExtra && it.course.category == "GE" }
        assertEquals(1, extras.size)
        assertEquals("Arts 1", extras.first().course.code)
    }

    @Test
    fun `both tracks sum to 158 academic 8 PE and 6 NSTP units`() {
        listOf("Health Informatics", "Statistical Computing").forEach { track ->
            val courses = CurriculumData.getCourseListForTrack(track)
            val acad = courses.filter { it.category != "PE" && it.category != "NSTP" }.sumOf { it.units }
            val pe = courses.filter { it.category == "PE" }.sumOf { it.units }
            val nstp = courses.filter { it.category == "NSTP" }.sumOf { it.units }
            assertEquals(158.0, acad, 1e-6)
            assertEquals(8.0, pe, 1e-6)
            assertEquals(6.0, nstp, 1e-6)
        }
    }
}
