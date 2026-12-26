package com.kidlearn.domain.usecase

import com.kidlearn.domain.model.BabyActivity
import java.util.TimeZone

/**
 * The day's plan: one activity from each development area, so no area is forgotten. Each area
 * cycles through its own list, changing at midnight in the family's time zone.
 */
fun activitiesForDay(
    activities: List<BabyActivity>,
    nowMillis: Long,
    zone: TimeZone = TimeZone.getDefault(),
): List<BabyActivity> {
    val localDay = (nowMillis + zone.getOffset(nowMillis)).floorDiv(MILLIS_PER_DAY)
    return activities.groupBy { it.area }.values.map { it[localDay.mod(it.size)] }
}

private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000
