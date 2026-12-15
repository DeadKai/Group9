package com.pouch.domain

/**
 * Keeps member names unique inside a group, so balances never show two different people
 * with the same name (e.g. a manually added "Anna" and a friend account called "Anna").
 */
object MemberNames {

    fun isTaken(name: String, members: List<Member>): Boolean =
        members.any { it.name.trim().equals(name.trim(), ignoreCase = true) }

    /** A member without an account who has the friend's name, so it is probably the same person. */
    fun linkCandidate(friendName: String, members: List<Member>): Member? =
        members.firstOrNull { it.userId == null && it.name.trim().equals(friendName.trim(), ignoreCase = true) }

    /**
     * A name nobody else in the group has:
     * "Anna" if free, else "Anna (anna.k)" from the e-mail, else "Anna (2)", "Anna (3)", ...
     */
    fun unique(name: String, email: String, members: List<Member>): String {
        val base = name.trim().ifBlank { "Pouch user" }
        if (!isTaken(base, members)) return base

        val hint = email.substringBefore("@").trim()
        if (hint.isNotEmpty()) {
            val withHint = "$base ($hint)"
            if (!isTaken(withHint, members)) return withHint
        }

        var number = 2
        while (isTaken("$base ($number)", members)) number++
        return "$base ($number)"
    }
}
