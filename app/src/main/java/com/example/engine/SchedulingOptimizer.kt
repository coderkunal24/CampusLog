package com.example.engine

import com.example.model.BookingRequest
import com.example.model.BookingStatus
import com.example.model.CampusSpace
import com.example.model.CandidateOption
import com.example.model.DayOption
import com.example.model.DraftBookingInput
import com.example.model.OptimizationReport
import com.example.model.PriorityType
import com.example.model.RequesterRole
import com.example.model.ScoreFactor
import com.example.model.TimeFormatters
import kotlin.math.roundToInt

sealed interface ValidationOutcome {
    data class Valid(val attendeeCount: Int) : ValidationOutcome
    data class Invalid(val errors: List<String>) : ValidationOutcome
}

object SchedulingOptimizer {

    fun validateInput(
        input: DraftBookingInput,
        spaces: List<CampusSpace>,
        existingBookings: List<BookingRequest>
    ): ValidationOutcome {
        val errors = mutableListOf<String>()

        val cleanTitle = input.title.trim()
        val cleanRequester = input.requesterName.trim()

        if (cleanTitle.length < 3) {
            errors += "Event title must be at least 3 characters."
        }
        if (cleanRequester.length < 2) {
            errors += "Requester name is required."
        }

        val attendees = input.attendeeCountText.trim().toIntOrNull()
        if (attendees == null || attendees <= 0) {
            errors += "Capacity needed must be a positive whole number."
        } else if (attendees > 500) {
            errors += "Capacity needed cannot exceed 500 seats for single-room scheduling."
        }

        if (input.endMinutes <= input.startMinutes) {
            errors += "End time (${TimeFormatters.formatMinutes(input.endMinutes)}) must be after start time (${TimeFormatters.formatMinutes(input.startMinutes)})."
        } else if (input.endMinutes - input.startMinutes < 30) {
            errors += "Minimum booking duration is 30 minutes."
        }

        if (input.startMinutes < 7 * 60 || input.endMinutes > 22 * 60) {
            errors += "Campus booking window is restricted to 07:00–22:00."
        }

        if (spaces.isEmpty()) {
            errors += "No campus spaces are currently loaded."
        }

        val targetSpaceId = input.preferredSpaceId.ifBlank {
            spaces.firstOrNull { it.type == input.requestedSpaceType }?.id ?: spaces.firstOrNull()?.id.orEmpty()
        }

        val duplicate = existingBookings.any { existing ->
            existing.status != BookingStatus.RESOLVED &&
                existing.spaceId == targetSpaceId &&
                existing.dayOfWeek == input.dayOfWeek &&
                existing.startMinutes == input.startMinutes &&
                existing.endMinutes == input.endMinutes &&
                existing.title.equals(cleanTitle, ignoreCase = true)
        }
        if (duplicate) {
            errors += "Duplicate request: '$cleanTitle' is already scheduled in this exact room and slot."
        }

        return if (errors.isEmpty() && attendees != null) {
            ValidationOutcome.Valid(attendees)
        } else {
            ValidationOutcome.Invalid(errors)
        }
    }

    fun evaluateRequest(
        input: DraftBookingInput,
        attendeeCount: Int,
        spaces: List<CampusSpace>,
        existingBookings: List<BookingRequest>
    ): OptimizationReport {
        val preferredSpace = spaces.find { it.id == input.preferredSpaceId }
            ?: pickBestInitialSpace(input, attendeeCount, spaces)

        val primary = scoreCandidate(
            input = input,
            attendeeCount = attendeeCount,
            space = preferredSpace,
            day = input.dayOfWeek,
            startMinutes = input.startMinutes,
            endMinutes = input.endMinutes,
            existingBookings = existingBookings,
            isPreferredMatch = true
        )

        val sameSlotCandidates = spaces
            .filter { it.id != preferredSpace.id }
            .map { space ->
                scoreCandidate(
                    input = input,
                    attendeeCount = attendeeCount,
                    space = space,
                    day = input.dayOfWeek,
                    startMinutes = input.startMinutes,
                    endMinutes = input.endMinutes,
                    existingBookings = existingBookings,
                    isPreferredMatch = false
                )
            }
            .filter { it.blockingBookingIds.isEmpty() }

        val duration = (input.endMinutes - input.startMinutes).coerceAtLeast(60)
        val alternateTimeCandidates = mutableListOf<CandidateOption>()
        val candidateDays = listOf(
            input.dayOfWeek,
            DayOption.entries.first { it.order == ((input.dayOfWeek.order % DayOption.entries.size) + 1) }
        )

        for (day in candidateDays) {
            for (space in spaces) {
                if (space.capacity < attendeeCount) continue
                val missingEquip = input.requiredEquipment - space.equipment
                if (missingEquip.isNotEmpty()) continue

                var cursor = space.openMinutes
                while (cursor + duration <= space.closeMinutes) {
                    val isSameAsRequested = day == input.dayOfWeek &&
                        cursor == input.startMinutes &&
                        space.id == preferredSpace.id
                    if (!isSameAsRequested) {
                        val scored = scoreCandidate(
                            input = input,
                            attendeeCount = attendeeCount,
                            space = space,
                            day = day,
                            startMinutes = cursor,
                            endMinutes = cursor + duration,
                            existingBookings = existingBookings,
                            isPreferredMatch = false
                        )
                        if (scored.blockingBookingIds.isEmpty() && scored.canPreemptIds.isEmpty()) {
                            alternateTimeCandidates += scored
                        }
                    }
                    cursor += 60
                }
            }
        }

        val topAlternatives = (sameSlotCandidates + alternateTimeCandidates)
            .distinctBy { "${it.space.id}_${it.dayOfWeek}_${it.startMinutes}_${it.endMinutes}" }
            .sortedWith(
                compareByDescending<CandidateOption> { it.score }
                    .thenBy { if (it.dayOfWeek == input.dayOfWeek) 0 else 1 }
                    .thenBy { kotlin.math.abs(it.startMinutes - input.startMinutes) }
            )
            .take(4)

        val hasConflict = primary.status == BookingStatus.CONFLICT || primary.canPreemptIds.isNotEmpty()
        val seatRatio = attendeeCount.toFloat() / preferredSpace.capacity.coerceAtLeast(1)
        val missingGear = input.requiredEquipment - preferredSpace.equipment
        val isSuboptimal = seatRatio < 0.45f || missingGear.isNotEmpty() || attendeeCount > preferredSpace.capacity

        val verdict = when {
            primary.blockingBookingIds.isNotEmpty() ->
                "Blocked by higher or equal priority booking in ${preferredSpace.code}. Choose a ranked alternative below."
            primary.canPreemptIds.isNotEmpty() ->
                "Conflict detected, but ${input.priority.label} outranks the existing booking. You can preempt or shift to an open slot."
            missingGear.isNotEmpty() ->
                "Slot is open, but ${preferredSpace.code} lacks ${missingGear.joinToString { it.label }}."
            attendeeCount > preferredSpace.capacity ->
                "Room capacity exceeded (${attendeeCount}/${preferredSpace.capacity} seats). Select a larger room."
            seatRatio < 0.45f ->
                "Approved with efficiency warning: only ${(seatRatio * 100).roundToInt()}% of ${preferredSpace.code}'s ${preferredSpace.capacity} seats used."
            else ->
                "Optimal match! Clean slot, strong seat utilization, and full equipment readiness."
        }

        return OptimizationReport(
            primaryEvaluation = primary,
            rankedAlternatives = topAlternatives,
            overallVerdict = verdict,
            hasConflict = hasConflict,
            isSuboptimalFit = isSuboptimal
        )
    }

    fun scoreCandidate(
        input: DraftBookingInput,
        attendeeCount: Int,
        space: CampusSpace,
        day: DayOption,
        startMinutes: Int,
        endMinutes: Int,
        existingBookings: List<BookingRequest>,
        isPreferredMatch: Boolean
    ): CandidateOption {
        val factors = mutableListOf<ScoreFactor>()
        var score = 0

        // 1. Priority tier score
        val priorityPts = input.priority.baseBonus
        score += priorityPts
        factors += ScoreFactor(
            label = "Priority Tier (${input.priority.label})",
            delta = priorityPts,
            detail = "Academic/Exam > Club/Workshop > General precedence",
            isPositive = true
        )

        // 2. Role alignment
        val rolePts = when {
            input.priority == PriorityType.ACADEMIC_EXAM &&
                (input.requesterRole == RequesterRole.FACULTY || input.requesterRole == RequesterRole.LAB_COORDINATOR) -> 6
            input.priority == PriorityType.CLUB_WORKSHOP && input.requesterRole == RequesterRole.CLUB_LEAD -> 5
            else -> 2
        }
        score += rolePts
        factors += ScoreFactor(
            label = "Requester Role (${input.requesterRole.label})",
            delta = rolePts,
            detail = "Role-to-event governance alignment",
            isPositive = true
        )

        // 3. Capacity fit & wasted seat penalty
        val ratio = attendeeCount.toFloat() / space.capacity.coerceAtLeast(1)
        val unusedSeats = (space.capacity - attendeeCount).coerceAtLeast(0)
        when {
            attendeeCount > space.capacity -> {
                val penalty = -45
                score += penalty
                factors += ScoreFactor(
                    label = "Capacity Overflow",
                    delta = penalty,
                    detail = "Needs $attendeeCount seats, ${space.code} only holds ${space.capacity}",
                    isPositive = false
                )
            }
            ratio >= 0.65f -> {
                val pts = 32
                score += pts
                factors += ScoreFactor(
                    label = "Optimal Seat Fit (${(ratio * 100).roundToInt()}%)",
                    delta = pts,
                    detail = "$attendeeCount/${space.capacity} seats filled with minimal waste",
                    isPositive = true
                )
            }
            ratio >= 0.45f -> {
                val pts = 22
                score += pts
                factors += ScoreFactor(
                    label = "Balanced Seat Fit (${(ratio * 100).roundToInt()}%)",
                    delta = pts,
                    detail = "$unusedSeats buffer seats available",
                    isPositive = true
                )
            }
            else -> {
                val penalty = if (ratio < 0.25f) -22 else -12
                score += penalty
                factors += ScoreFactor(
                    label = "Wasted Capacity Penalty (${(ratio * 100).roundToInt()}%)",
                    delta = penalty,
                    detail = "$unusedSeats empty seats left unused in ${space.code}",
                    isPositive = false
                )
            }
        }

        // 4. Equipment match
        val missingEquipment = input.requiredEquipment - space.equipment
        if (missingEquipment.isEmpty()) {
            val pts = 24
            score += pts
            factors += ScoreFactor(
                label = "Equipment Ready",
                delta = pts,
                detail = if (input.requiredEquipment.isEmpty()) "No specialized gear required"
                else "All ${input.requiredEquipment.size} required items verified",
                isPositive = true
            )
        } else {
            val penalty = -(missingEquipment.size * 18)
            score += penalty
            factors += ScoreFactor(
                label = "Missing Equipment (${missingEquipment.size})",
                delta = penalty,
                detail = "Missing: ${missingEquipment.joinToString { it.label }}",
                isPositive = false
            )
        }

        // 5. Space type alignment
        if (space.type == input.requestedSpaceType) {
            score += 8
            factors += ScoreFactor(
                label = "Space Type Match",
                delta = 8,
                detail = "${space.type.label} matches request",
                isPositive = true
            )
        } else {
            score -= 4
            factors += ScoreFactor(
                label = "Cross-Type Substitute",
                delta = -4,
                detail = "Using ${space.type.label} instead of ${input.requestedSpaceType.label}",
                isPositive = false
            )
        }

        // 6. Time overlap & priority conflict detection
        val overlaps = existingBookings.filter { existing ->
            existing.status != BookingStatus.RESOLVED &&
                existing.spaceId == space.id &&
                existing.dayOfWeek == day &&
                existing.startMinutes < endMinutes &&
                startMinutes < existing.endMinutes
        }

        val blocking = mutableListOf<String>()
        val preemptable = mutableListOf<String>()
        overlaps.forEach { existing ->
            if (input.priority.rank > existing.priority.rank) {
                preemptable += existing.id
            } else {
                blocking += existing.id
            }
        }

        var conflictSummary: String? = null
        val status: BookingStatus = when {
            blocking.isNotEmpty() -> {
                score -= 40
                val names = overlaps.filter { it.id in blocking }
                    .joinToString { "${it.title} (${it.priority.label}, ${TimeFormatters.formatRange(it.startMinutes, it.endMinutes)})" }
                conflictSummary = "Blocked by: $names"
                factors += ScoreFactor(
                    label = "Hard Time Conflict",
                    delta = -40,
                    detail = conflictSummary,
                    isPositive = false
                )
                BookingStatus.CONFLICT
            }
            preemptable.isNotEmpty() -> {
                score -= 14
                val names = overlaps.filter { it.id in preemptable }
                    .joinToString { "${it.title} (${it.priority.label})" }
                conflictSummary = "Overlaps lower-priority slot: $names — priority override eligible"
                factors += ScoreFactor(
                    label = "Priority Override Conflict",
                    delta = -14,
                    detail = conflictSummary,
                    isPositive = false
                )
                BookingStatus.CONFLICT
            }
            attendeeCount > space.capacity || missingEquipment.isNotEmpty() || ratio < 0.40f -> {
                BookingStatus.NEEDS_REVIEW
            }
            else -> {
                BookingStatus.APPROVED
            }
        }

        // Operating hours check
        if (startMinutes < space.openMinutes || endMinutes > space.closeMinutes) {
            score -= 30
            factors += ScoreFactor(
                label = "Outside Operating Hours",
                delta = -30,
                detail = "${space.code} is open ${TimeFormatters.formatRange(space.openMinutes, space.closeMinutes)}",
                isPositive = false
            )
        }

        val finalScore = score.coerceIn(0, 100)
        val explanation = buildString {
            append("${space.code} (${day.shortLabel} ${TimeFormatters.formatRange(startMinutes, endMinutes)}) scored $finalScore/100. ")
            val topIssue = factors.firstOrNull { !it.isPositive }
            if (topIssue != null) {
                append(topIssue.detail)
            } else {
                append("Zero conflicts, $attendeeCount/${space.capacity} seat fit, all equipment present.")
            }
        }

        return CandidateOption(
            space = space,
            dayOfWeek = day,
            startMinutes = startMinutes,
            endMinutes = endMinutes,
            score = finalScore,
            status = status,
            isPreferredMatch = isPreferredMatch,
            canPreemptIds = preemptable,
            blockingBookingIds = blocking,
            conflictSummary = conflictSummary,
            factors = factors,
            summaryExplanation = explanation
        )
    }

    private fun pickBestInitialSpace(
        input: DraftBookingInput,
        attendeeCount: Int,
        spaces: List<CampusSpace>
    ): CampusSpace {
        return spaces.maxByOrNull { space ->
            var rank = 0
            if (space.type == input.requestedSpaceType) rank += 25
            if (space.capacity >= attendeeCount) rank += 20
            val missing = (input.requiredEquipment - space.equipment).size
            rank -= missing * 15
            rank
        } ?: spaces.first()
    }
}
