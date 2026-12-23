package com.example

import org.junit.Assert.*
import org.junit.Test

class DailyTaskTest {
    private val task = DailyTask("1","2026-12-23","Project",50)
    @Test fun notBeforeDate() = assertFalse(task.pending("2026-12-22"))
    @Test fun dueToday() = assertTrue(task.pending("2026-12-23"))
    @Test fun overdue() = assertTrue(task.pending("2027-01-01"))
    @Test fun stopOnCompletion() = assertFalse(task.copy(progress=100).pending("2026-12-24"))
    @Test fun reopened() = assertTrue(task.copy(progress=0).pending("2026-12-24"))
}
