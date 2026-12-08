package com.example.ai

import com.example.engine.SchedulingOptimizer
import com.example.model.BookingRequest
import com.example.model.BookingStatus
import com.example.model.CampusSpace
import com.example.model.DraftBookingInput
import com.example.model.OptimizationReport
import com.example.model.TimeFormatters
import kotlinx.coroutines.delay

sealed interface AiAdvisorState {
    data object Idle : AiAdvisorState
    data object Loading : AiAdvisorState
    data class Ready(
        val headline: String,
        val recommendation: String,
        val suggestedAction: String,
        val isSampleFallback: Boolean = true,
        val firebaseNotice: String = "Sample AI Advisory (Offline Mode) — Connect Firebase AI Logic to enable live Gemini recommendations."
    ) : AiAdvisorState

    data class Error(val message: String) : AiAdvisorState
}

interface AiAdvisorRepository {
    suspend fun getRequestRecommendation(
        input: DraftBookingInput,
        report: OptimizationReport
    ): AiAdvisorState.Ready

    suspend fun getExistingBookingAdvice(
        booking: BookingRequest,
        spaces: List<CampusSpace>,
        allBookings: List<BookingRequest>
    ): AiAdvisorState.Ready
}

/**
 * Sample AI Decision Assistant used when Firebase AI Logic is not enabled.
 * Routed behind [AiAdvisorRepository] so live Firebase.ai Gemini models can be
 * swapped in cleanly without changing ViewModel or UI layers.
 */
class SampleAiAdvisorRepository : AiAdvisorRepository {

    override suspend fun getRequestRecommendation(
        input: DraftBookingInput,
        report: OptimizationReport
    ): AiAdvisorState.Ready {
        delay(220)
        val primary = report.primaryEvaluation
        val bestAlt = report.rankedAlternatives.firstOrNull()
        val timeRange = TimeFormatters.formatRange(primary.startMinutes, primary.endMinutes)

        val (headline, body, action) = when {
            primary.canPreemptIds.isNotEmpty() -> {
                val altHint = bestAlt?.let {
                    "Alternatively, ${it.space.code} on ${it.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(it.startMinutes, it.endMinutes)} scores ${it.score}/100 with zero displacement."
                } ?: "Consider shifting by 60 minutes if you prefer zero disruption."
                Triple(
                    "Sample AI: Priority Preemption Eligible",
                    "${input.priority.label} outranks the overlapping booking in ${primary.space.code} ($timeRange). $altHint",
                    "Approve ${input.priority.label} override or book ${bestAlt?.space?.code ?: "alternative slot"}"
                )
            }

            primary.blockingBookingIds.isNotEmpty() -> {
                val altHint = bestAlt?.let {
                    "Best conflict-free match is ${it.space.code} (${it.space.name}) on ${it.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(it.startMinutes, it.endMinutes)} at ${it.score}/100."
                } ?: "Try adjusting the day or reducing required specialized gear."
                Triple(
                    "Sample AI: Hard Conflict Detected",
                    "${primary.space.code} is locked by an equal or higher-priority reservation during ${primary.dayOfWeek.shortLabel} $timeRange. $altHint",
                    bestAlt?.let { "Switch to ${it.space.code} (${it.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(it.startMinutes, it.endMinutes)})" }
                        ?: "Adjust time window"
                )
            }

            report.isSuboptimalFit -> {
                val altHint = bestAlt?.let {
                    "${it.space.code} (${it.space.capacity} seats) raises efficiency to ${it.score}/100 while preserving your required equipment."
                } ?: "Right-sizing the room frees larger auditoriums for campus-wide events."
                Triple(
                    "Sample AI: Resource Efficiency Upgrade",
                    "${primary.summaryExplanation} $altHint",
                    bestAlt?.let { "Reassign to ${it.space.code} (${it.score}/100)" } ?: "Review room fit"
                )
            }

            else -> {
                Triple(
                    "Sample AI: Optimal Slot Verified",
                    "${primary.space.code} satisfies capacity (${input.attendeeCountText}/${primary.space.capacity} seats), equipment, and ${input.priority.label} priority with zero conflicts.",
                    "Confirm booking in ${primary.space.code}"
                )
            }
        }

        return AiAdvisorState.Ready(
            headline = headline,
            recommendation = body,
            suggestedAction = action,
            isSampleFallback = true
        )
    }

    override suspend fun getExistingBookingAdvice(
        booking: BookingRequest,
        spaces: List<CampusSpace>,
        allBookings: List<BookingRequest>
    ): AiAdvisorState.Ready {
        delay(180)
        val draft = DraftBookingInput(
            title = booking.title,
            requesterName = booking.requesterName,
            requesterRole = booking.requesterRole,
            preferredSpaceId = booking.spaceId,
            requestedSpaceType = booking.requestedSpaceType,
            dayOfWeek = booking.dayOfWeek,
            startMinutes = booking.startMinutes,
            endMinutes = booking.endMinutes,
            attendeeCountText = booking.attendeeCount.toString(),
            requiredEquipment = booking.requiredEquipment,
            priority = booking.priority
        )
        val others = allBookings.filter { it.id != booking.id }
        val report = SchedulingOptimizer.evaluateRequest(draft, booking.attendeeCount, spaces, others)
        val bestAlt = report.rankedAlternatives.firstOrNull()

        return when (booking.status) {
            BookingStatus.CONFLICT -> {
                val headline = if (report.primaryEvaluation.canPreemptIds.isNotEmpty()) {
                    "Sample AI: Resolve via Priority Rule or Move"
                } else {
                    "Sample AI: Reassign to Open Slot"
                }
                val advice = buildString {
                    append(booking.conflictReason ?: "Overlapping schedule detected.")
                    if (bestAlt != null) {
                        append(" Recommended clean move: ${bestAlt.space.code} on ${bestAlt.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(bestAlt.startMinutes, bestAlt.endMinutes)} (Score ${bestAlt.score}/100).")
                    }
                }
                AiAdvisorState.Ready(
                    headline = headline,
                    recommendation = advice,
                    suggestedAction = bestAlt?.let { "Apply ${it.space.code} (${it.score}/100)" } ?: "Review overlap"
                )
            }

            BookingStatus.NEEDS_REVIEW -> {
                val advice = buildString {
                    append(booking.scoreSummary)
                    if (bestAlt != null) {
                        append(" Moving to ${bestAlt.space.code} (${bestAlt.space.capacity} seats) eliminates wasted capacity and scores ${bestAlt.score}/100.")
                    }
                }
                AiAdvisorState.Ready(
                    headline = "Sample AI: Capacity Optimization",
                    recommendation = advice,
                    suggestedAction = bestAlt?.let { "Move to ${it.space.code}" } ?: "Keep current room"
                )
            }

            else -> {
                AiAdvisorState.Ready(
                    headline = "Sample AI: Healthy Reservation",
                    recommendation = "Current reservation holds a ${booking.matchScore}/100 fit score with no scheduling collisions.",
                    suggestedAction = "No changes needed"
                )
            }
        }
    }
}
