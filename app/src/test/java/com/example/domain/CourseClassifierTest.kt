package com.example.domain

import com.example.data.CurriculumData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseClassifierTest {

    @Test
    fun `isPeCourse avoids substring false positives`() {
        assertTrue(CourseClassifier.isPeCourse("PE 1"))
        assertTrue(CourseClassifier.isPeCourse("PE 2"))
        assertTrue(CourseClassifier.isPeCourse("P.E. 3"))
        assertTrue(CourseClassifier.isPeCourse("PATHFIT 1"))

        assertFalse(CourseClassifier.isPeCourse("SPEECH 1"))
        assertFalse(CourseClassifier.isPeCourse("PERSPECTIVE"))
        assertFalse(CourseClassifier.isPeCourse("COMPEN 101"))
        assertFalse(CourseClassifier.isPeCourse("PEOPLE"))
        assertFalse(CourseClassifier.isPeCourse("CMSC 123"))
        assertFalse(CourseClassifier.isPeCourse("NSTP 1"))
    }

    @Test
    fun `isNstpCourse detects NSTP variants accurately`() {
        assertTrue(CourseClassifier.isNstpCourse("NSTP 1"))
        assertTrue(CourseClassifier.isNstpCourse("CWTS 2"))
        assertTrue(CourseClassifier.isNstpCourse("LTS 1"))
        assertTrue(CourseClassifier.isNstpCourse("ROTC 1"))
        assertFalse(CourseClassifier.isNstpCourse("PE 1"))
        assertFalse(CourseClassifier.isNstpCourse("CMSC 125"))
    }

    @Test
    fun `isGeCourse matches GE codes and NatSci II alias`() {
        assertTrue(CourseClassifier.isGeCourse("GE 1", CurriculumData.ALL_GE_CODES))
        assertTrue(CourseClassifier.isGeCourse("Wika 1", CurriculumData.ALL_GE_CODES))
        assertTrue(CourseClassifier.isGeCourse("NatSci II", CurriculumData.ALL_GE_CODES))
        assertTrue(CourseClassifier.isGeCourse("Natural Science II", CurriculumData.ALL_GE_CODES))
        assertFalse(CourseClassifier.isGeCourse("CMSC 11", CurriculumData.ALL_GE_CODES))
    }

    @Test
    fun `sort categories enforce CMSC then majors then GE then PE then NSTP`() {
        assertEquals(1, CourseClassifier.getSortCategory("CMSC 123"))
        assertEquals(2, CourseClassifier.getSortCategory("Math 83"))
        assertEquals(2, CourseClassifier.getSortCategory("Stat 121"))
        assertEquals(3, CourseClassifier.getSortCategory("Wika 1", isGE = true))
        assertEquals(3, CourseClassifier.getSortCategory("Math 10"))
        assertEquals(3, CourseClassifier.getSortCategory("PI 100"))
        assertEquals(4, CourseClassifier.getSortCategory("PE 1", isPEorNSTP = true))
        assertEquals(5, CourseClassifier.getSortCategory("NSTP 1", isPEorNSTP = true))
        assertEquals(5, CourseClassifier.getSortCategory("NSTP-1", isPEorNSTP = true))
        assertEquals(3, CourseClassifier.getSortCategory("MATH10"))
    }

    @Test
    fun `natural course number key handles minor versions and PE normalization`() {
        assertTrue(
            CourseClassifier.courseNumberKey("CMSC 128.2").second <
                CourseClassifier.courseNumberKey("CMSC 128.10").second
        )
        assertEquals("PE", CourseClassifier.coursePrefix("P.E. 2"))
        assertEquals("PE", CourseClassifier.coursePrefix("PE 1"))
        assertEquals("NATURAL SCIENCE II", CourseClassifier.canonicalGeCode("Nat. Sci.  II"))
    }
}
