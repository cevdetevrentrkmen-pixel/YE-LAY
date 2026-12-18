package org.example.yesilayhareket

import android.content.Context

class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("yesilay_progress", Context.MODE_PRIVATE)

    fun recordActivity(nowMs: Long = System.currentTimeMillis()): Pair<Int, Int> {
        val dayMs = 86_400_000L
        val currentDay = nowMs / dayMs
        val lastMs = prefs.getLong("last_activity_epoch_ms", 0L)
        val lastDay = if (lastMs > 0L) lastMs / dayMs else currentDay - 2

        val newCount = prefs.getInt("completed_rides_count", 0) + 1
        val prevStreak = prefs.getInt("current_streak_days", 0)
        val newStreak = when {
            lastMs == 0L -> 1
            currentDay == lastDay -> prevStreak.coerceAtLeast(1)
            currentDay == lastDay + 1 -> prevStreak + 1
            else -> 1
        }

        prefs.edit()
            .putInt("completed_rides_count", newCount)
            .putInt("current_streak_days", newStreak)
            .putLong("last_activity_epoch_ms", nowMs)
            .apply()

        return Pair(newCount, newStreak)
    }

    fun getStats(): Pair<Int, Int> {
        val count = prefs.getInt("completed_rides_count", 0)
        val streak = prefs.getInt("current_streak_days", 0)
        return Pair(count, streak)
    }
}
