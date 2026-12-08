package com.example

import com.example.data.CampusSampleData
import com.example.engine.SchedulingOptimizer
import com.example.engine.ValidationOutcome
import com.example.model.BookingStatus
import com.example.model.DayOption
import com.example.model.DraftBookingInput
import com.example.model.EquipmentItem
import com.example.model.PriorityType
import com.example.model.RequesterRole
import com.example.model.SpaceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SchedulingOptimizerTest {

    private val spaces = CampusSampleData.initialSpaces
    private val bookings = CampusSampleData.initialBookings

    @Test
    fun validateInput_rejectsInvalidTimeAndNegativeCapacity() {
        val invalid = DraftBookingInput(
            title = "AI",
            requesterName = "",
            startMinutes = 15 * 60,
            endMinutes = 14 * 60,
            attendeeCountText = "-5"
        )
        val outcome = SchedulingOptimizer.validateInput(invalid, spaces, bookings)
        assertTrue(outcome is ValidationOutcome.Invalid)
        val errors = (outcome as ValidationOutcome.Invalid).errors
        assertTrue(errors.any { it.contains("title", ignoreCase = true) })
        assertTrue(errors.any { it.contains("End time", ignoreCase = true) })
        assertTrue(errors.any { it.contains("Capacity", ignoreCase = true) })
    }

    @Test
    fun evaluateRequest_detectsPriorityOverrideOnLowerPriorityOverlap() {
        // bk_102 is General Meeting in space_lab_302 Tue 14:00-16:00
        val examPreset = CampusSampleData.quickTestPresets.first().input
        val report = SchedulingOptimizer.evaluateRequest(examPreset, 34, spaces, bookings)

        assertTrue(report.hasConflict)
        assertTrue(report.primaryEvaluation.canPreemptIds.contains("bk_102"))
        assertTrue(report.primaryEvaluation.blockingBookingIds.isEmpty())
    }

    @Test
    fun evaluateRequest_penalizesWastedSeatCapacityAndSuggestsSmallerRoom() {
        val wastePreset = CampusSampleData.quickTestPresets[1].input
        val report = SchedulingOptimizer.evaluateRequest(wastePreset, 14, spaces, bookings)

        assertTrue(report.isSuboptimalFit)
        assertTrue(
            report.primaryEvaluation.factors.any {
                !it.isPositive && it.label.contains("Wasted Capacity", ignoreCase = true)
            }
        )
        val topAlt = report.rankedAlternatives.firstOrNull()
        assertTrue(topAlt != null && topAlt.space.capacity < 120)
        assertEquals(BookingStatus.APPROVED, topAlt?.status)
    }

    @Test
    fun evaluateRequest_flagsMissingEquipmentAndRecommendsEquippedLab() {
        val gearPreset = CampusSampleData.quickTestPresets[2].input
        val report = SchedulingOptimizer.evaluateRequest(gearPreset, 22, spaces, bookings)

        assertTrue(
            report.primaryEvaluation.factors.any {
                !it.isPositive && it.label.contains("Missing Equipment", ignoreCase = true)
            }
        )
        val bestAlt = report.rankedAlternatives.firstOrNull()
        assertTrue(bestAlt != null && bestAlt.space.equipment.containsAll(gearPreset.requiredEquipment))
    }

    @Test
    fun evaluateRequest_cleanOptimalSlotGetsApprovedWithHighScore() {
        val clean = DraftBookingInput(
            title = "Algorithms Honors Seminar",
            requesterName = "Dr. Lin",
            requesterRole = RequesterRole.FACULTY,
            preferredSpaceId = "space_sem_205",
            requestedSpaceType = SpaceType.SEMINAR_ROOM,
            dayOfWeek = DayOption.SAT,
            startMinutes = 10 * 60,
            endMinutes = 12 * 60,
            attendeeCountText = "20",
            requiredEquipment = setOf(EquipmentItem.PROJECTOR, EquipmentItem.WHITEBOARD),
            priority = PriorityType.ACADEMIC_EXAM
        )
        val report = SchedulingOptimizer.evaluateRequest(clean, 20, spaces, bookings)
        assertEquals(BookingStatus.APPROVED, report.primaryEvaluation.status)
        assertTrue(report.primaryEvaluation.score >= 90)
    }
}
