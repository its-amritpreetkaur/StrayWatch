package com.example.straywatch

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue

object UserRepo {
    private val db get() = FirebaseFirestore.getInstance()

    /** Call this right after a successful signup to create the user's profile doc. */
    fun createProfile(uid: String, name: String, email: String) {
        val profile = hashMapOf(
            "name" to name,
            "email" to email,
            "trustScore" to 50,      // starts neutral; goes up with accurate reports, down with flags
            "reportsSubmitted" to 0,
            "fakeFlagCount" to 0,
            "shadowbanned" to false
        )
        db.collection("users").document(uid).set(profile)
    }

    /** Vote weight: a trusted user's "Resolved" vote counts for more. */
    fun getTrustWeight(trustScore: Int): Int = when {
        trustScore >= 80 -> 3
        trustScore >= 50 -> 1
        else -> 1 // never let low trust fully block voting, just don't boost it
    }

    /** Someone flagged a report as fake. After 3 flags, the report's author is shadowbanned. */
    fun flagReportAuthor(authorUid: String) {
        val ref = db.collection("users").document(authorUid)
        db.runTransaction { t ->
            val snap = t.get(ref)
            val flags = (snap.getLong("fakeFlagCount") ?: 0L) + 1
            t.update(ref, "fakeFlagCount", flags)
            if (flags >= 3) t.update(ref, "shadowbanned", true)
            null
        }
    }

    fun rewardAccurateReport(uid: String) {
        db.collection("users").document(uid).update("trustScore", FieldValue.increment(2))
    }
}