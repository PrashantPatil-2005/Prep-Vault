package com.prashant.prepvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SubjectRulesTest {
    private val existing = listOf("DSA", "OS", "System Design")

    @Test fun onlyDsaIsLocked() {
        assert(SubjectRules.isLocked("dsa"))
        assert(!SubjectRules.isLocked("OS"))
    }

    @Test fun newName_isAccepted() = assertNull(SubjectRules.nameError("Compilers", existing))

    @Test fun blank_isRejected() = assertNotNull(SubjectRules.nameError("   ", existing))

    @Test fun duplicate_isRejected_ignoringCaseAndSpacing() {
        assertNotNull(SubjectRules.nameError("dsa", existing))
        assertNotNull(SubjectRules.nameError("  system   design ", existing))
    }

    @Test fun tooLong_isRejected() {
        assertNull(SubjectRules.nameError("a".repeat(40), existing))
        assertNotNull(SubjectRules.nameError("a".repeat(41), existing))
    }

    @Test fun clean_trimsAndCollapsesSpaces() = assertEquals("Machine Learning", SubjectRules.clean("  Machine   Learning "))
}
