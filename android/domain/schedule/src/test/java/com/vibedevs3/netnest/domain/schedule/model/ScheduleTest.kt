package com.vibedevs3.netnest.domain.schedule.model

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZonedDateTime
import java.time.ZoneId

class ScheduleTest {

    @Test
    fun `disabled schedule is not active`() {
        val schedule = Schedule(
            id = 1,
            name = "Test",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "08:00",
            endTime = "20:00",
            timezone = "UTC",
            enabled = false
        )
        assertFalse(schedule.isCurrentlyActive())
    }

    @Test
    fun `paused schedule is not active`() {
        val now = System.currentTimeMillis()
        val schedule = Schedule(
            id = 1,
            name = "Test",
            policyId = 1,
            days = "0,1,2,3,4,5,6",
            startTime = "00:00",
            endTime = "23:59",
            timezone = "UTC",
            enabled = true,
            pausedUntil = now + 60_000L
        )
        assertTrue(schedule.isPaused)
        assertFalse(schedule.isCurrentlyActive(now))
    }

    @Test
    fun `normal daytime schedule evaluates correctly`() {
        // Monday 10:00 UTC
        val monday10am = ZonedDateTime.of(2026, 10, 19, 10, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        // Monday 21:00 UTC
        val monday9pm = ZonedDateTime.of(2026, 10, 19, 21, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        // Tuesday 10:00 UTC
        val tuesday10am = ZonedDateTime.of(2026, 10, 20, 10, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()

        val schedule = Schedule(
            id = 1,
            name = "Study Hours",
            policyId = 1,
            days = "0", // Monday only
            startTime = "08:00",
            endTime = "18:00",
            timezone = "UTC",
            enabled = true
        )

        assertTrue(schedule.isCurrentlyActive(monday10am))
        assertFalse(schedule.isCurrentlyActive(monday9pm))
        assertFalse(schedule.isCurrentlyActive(tuesday10am))
    }

    @Test
    fun `cross-midnight bedtime schedule evaluates correctly`() {
        // Schedule: Monday night from 22:00 to Tuesday morning 07:00
        val schedule = Schedule(
            id = 2,
            name = "Bedtime Downtime",
            policyId = 2,
            days = "0", // Monday
            startTime = "22:00",
            endTime = "07:00",
            timezone = "UTC",
            enabled = true
        )
        assertTrue(schedule.isCrossMidnight)

        // Monday 23:00 UTC -> active
        val monday11pm = ZonedDateTime.of(2026, 10, 19, 23, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertTrue(schedule.isCurrentlyActive(monday11pm))

        // Tuesday 06:00 UTC -> active (morning block following active Monday)
        val tuesday6am = ZonedDateTime.of(2026, 10, 20, 6, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertTrue(schedule.isCurrentlyActive(tuesday6am))

        // Tuesday 08:00 UTC -> inactive (after 07:00)
        val tuesday8am = ZonedDateTime.of(2026, 10, 20, 8, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertFalse(schedule.isCurrentlyActive(tuesday8am))

        // Monday 06:00 UTC -> inactive (Sunday was not an active day)
        val monday6am = ZonedDateTime.of(2026, 10, 19, 6, 0, 0, 0, ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertFalse(schedule.isCurrentlyActive(monday6am))
    }
}
