package com.example.straywatch

import android.location.Location

/**
 * Time-decay logic (client-side, no backend job needed):
 * - Still "Reported" if resolveWeight hasn't crossed the threshold it's under 4h old
 * - Fades to "Stale" after 4h with no resolution
 * Actual deletion after 12h would need a Cloud Function on a schedule — mention that as
 * future scope, don't try to build it before Wednesday.
 */
fun effectiveStatus(storedStatus: String, timestampMillis: Long): String {
    if (storedStatus == "Resolved") return "Resolved"
    val ageHours = (System.currentTimeMillis() - timestampMillis) / (1000 * 60 * 60.0)
    return if (ageHours >= 4) "Stale" else "Reported"
}

/** GPS fencing: returns true if the user is within the given radius (meters) of the report. */
fun isWithinRange(userLat: Double, userLng: Double, reportLat: Double, reportLng: Double, radiusMeters: Float = 200f): Boolean {
    val results = FloatArray(1)
    Location.distanceBetween(userLat, userLng, reportLat, reportLng, results)
    return results[0] <= radiusMeters
}