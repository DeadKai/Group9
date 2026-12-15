package com.pouch.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MemberNamesTest {

    private val owner = Member("o", "Rico", userId = "uid-rico")
    private val manualAnna = Member("m1", "Anna")

    @Test
    fun `free name stays as it is`() {
        assertEquals("Anna", MemberNames.unique("Anna", "anna.k@mail.com", listOf(owner)))
    }

    @Test
    fun `taken name gets the e-mail name added`() {
        assertEquals("Anna (anna.k)", MemberNames.unique("Anna", "anna.k@mail.com", listOf(owner, manualAnna)))
    }

    @Test
    fun `taken name without e-mail gets a number`() {
        val members = listOf(owner, manualAnna, Member("m2", "Anna (2)"))
        assertEquals("Anna (3)", MemberNames.unique("anna", "", members))
    }

    @Test
    fun `manual member with the same name is offered for linking`() {
        assertEquals(manualAnna, MemberNames.linkCandidate("anna ", listOf(owner, manualAnna)))
    }

    @Test
    fun `member that already has an account is not offered for linking`() {
        assertNull(MemberNames.linkCandidate("Rico", listOf(owner, manualAnna)))
    }
}
