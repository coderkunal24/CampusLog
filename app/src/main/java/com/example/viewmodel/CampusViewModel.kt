package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAdvisorRepository
import com.example.ai.AiAdvisorState
import com.example.ai.SampleAiAdvisorRepository
import com.example.data.CampusDatabase
import com.example.data.CampusRepository
import com.example.data.CampusSampleData
import com.example.engine.SchedulingOptimizer
import com.example.engine.ValidationOutcome
import com.example.model.AnalyticsSummary
import com.example.model.BookingRequest
import com.example.model.BookingStatus
import com.example.model.CampusSpace
import com.example.model.CandidateOption
import com.example.model.DayOption
import com.example.model.DraftBookingInput
import com.example.model.EquipmentItem
import com.example.model.OptimizationReport
import com.example.model.PriorityType
import com.example.model.QuickTestPreset
import com.example.model.RequesterRole
import com.example.model.SpaceType
import com.example.model.TimeFormatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

data class ScheduleFilters(
    val searchQuery: String = "",
    val dayFilter: DayOption? = null,
    val statusFilter: BookingStatus? = null,
    val priorityFilter: PriorityType? = null
)

data class BookingDetailInspection(
    val booking: BookingRequest,
    val bestAlternative: CandidateOption?,
    val aiAdvice: AiAdvisorState
)

data class CampusUiState(
    val spaces: List<CampusSpace> = emptyList(),
    val allBookings: List<BookingRequest> = emptyList(),
    val filteredBookings: List<BookingRequest> = emptyList(),
    val filters: ScheduleFilters = ScheduleFilters(),
    val analytics: AnalyticsSummary = AnalyticsSummary(0, 0, 0, 0, 0),
    val draft: DraftBookingInput = DraftBookingInput(),
    val validationErrors: List<String> = emptyList(),
    val optimizationReport: OptimizationReport? = null,
    val aiState: AiAdvisorState = AiAdvisorState.Idle,
    val inspection: BookingDetailInspection? = null,
    val bannerMessage: String? = null,
    val isLoading: Boolean = true
)

class CampusViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CampusRepository
    private val aiAdvisor: AiAdvisorRepository = SampleAiAdvisorRepository()

    private val _filters = MutableStateFlow(ScheduleFilters())
    private val _draft = MutableStateFlow(DraftBookingInput())
    private val _validationErrors = MutableStateFlow<List<String>>(emptyList())
    private val _report = MutableStateFlow<OptimizationReport?>(null)
    private val _aiState = MutableStateFlow<AiAdvisorState>(AiAdvisorState.Idle)
    private val _inspection = MutableStateFlow<BookingDetailInspection?>(null)
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _isSeeded = MutableStateFlow(false)

    init {
        val dao = CampusDatabase.getInstance(application).campusDao()
        repository = CampusRepository(dao)
        viewModelScope.launch {
            repository.ensureSeeded()
            _isSeeded.value = true
        }
    }

    private data class CoreData(
        val spaces: List<CampusSpace>,
        val bookings: List<BookingRequest>,
        val resolvedCount: Int,
        val filters: ScheduleFilters
    )

    private data class DraftState(
        val draft: DraftBookingInput,
        val errors: List<String>,
        val report: OptimizationReport?,
        val aiState: AiAdvisorState,
        val inspection: BookingDetailInspection?,
        val banner: String?
    )

    private val coreFlow = combine(
        repository.spaces,
        repository.bookings,
        repository.conflictsResolvedCount,
        _filters
    ) { spaces, bookings, resolved, filters ->
        CoreData(spaces, bookings, resolved, filters)
    }

    private val draftFlow = combine(
        _draft,
        _validationErrors,
        _report,
        _aiState,
        _inspection,
        _bannerMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        DraftState(
            draft = values[0] as DraftBookingInput,
            errors = values[1] as List<String>,
            report = values[2] as OptimizationReport?,
            aiState = values[3] as AiAdvisorState,
            inspection = values[4] as BookingDetailInspection?,
            banner = values[5] as String?
        )
    }

    val uiState: StateFlow<CampusUiState> = combine(
        coreFlow,
        draftFlow,
        _isSeeded
    ) { core, draftState, seeded ->
        val spaceLookup = core.spaces.associateBy { it.id }
        val filtered = core.bookings.filter { booking ->
            val q = core.filters.searchQuery.trim()
            val space = spaceLookup[booking.spaceId]
            val matchesQuery = q.isEmpty() ||
                booking.title.contains(q, ignoreCase = true) ||
                booking.requesterName.contains(q, ignoreCase = true) ||
                (space?.code?.contains(q, ignoreCase = true) == true) ||
                (space?.name?.contains(q, ignoreCase = true) == true)
            val matchesDay = core.filters.dayFilter == null || booking.dayOfWeek == core.filters.dayFilter
            val matchesStatus = core.filters.statusFilter == null || booking.status == core.filters.statusFilter
            val matchesPriority = core.filters.priorityFilter == null || booking.priority == core.filters.priorityFilter
            matchesQuery && matchesDay && matchesStatus && matchesPriority
        }

        val analytics = computeAnalytics(core.spaces, core.bookings, core.resolvedCount)

        CampusUiState(
            spaces = core.spaces,
            allBookings = core.bookings,
            filteredBookings = filtered,
            filters = core.filters,
            analytics = analytics,
            draft = draftState.draft,
            validationErrors = draftState.errors,
            optimizationReport = draftState.report,
            aiState = draftState.aiState,
            inspection = draftState.inspection,
            bannerMessage = draftState.banner,
            isLoading = !seeded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CampusUiState()
    )

    private fun computeAnalytics(
        spaces: List<CampusSpace>,
        bookings: List<BookingRequest>,
        resolvedCount: Int
    ): AnalyticsSummary {
        val active = bookings.filter { it.status == BookingStatus.APPROVED }
        val conflicts = bookings.count { it.status == BookingStatus.CONFLICT }
        val reviews = bookings.count { it.status == BookingStatus.NEEDS_REVIEW }
        // Total available weekly operating slot-hours across campus spaces (6 days * 8h representative active window)
        val totalCapacityMinutes = (spaces.size.coerceAtLeast(1)) * 6 * 8 * 60
        val bookedMinutes = active.sumOf { (it.endMinutes - it.startMinutes).coerceAtLeast(0) }
        val utilPercent = ((bookedMinutes.toFloat() / totalCapacityMinutes) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        return AnalyticsSummary(
            utilizationRatePercent = utilPercent,
            activeBookingsCount = active.size,
            conflictCount = conflicts,
            reviewCount = reviews,
            conflictsResolvedCount = resolvedCount
        )
    }

    fun updateSearchQuery(query: String) {
        _filters.update { it.copy(searchQuery = query) }
    }

    fun updateDayFilter(day: DayOption?) {
        _filters.update { it.copy(dayFilter = if (it.dayFilter == day) null else day) }
    }

    fun updateStatusFilter(status: BookingStatus?) {
        _filters.update { it.copy(statusFilter = if (it.statusFilter == status) null else status) }
    }

    fun updatePriorityFilter(priority: PriorityType?) {
        _filters.update { it.copy(priorityFilter = if (it.priorityFilter == priority) null else priority) }
    }

    fun clearFilters() {
        _filters.value = ScheduleFilters()
    }

    fun updateDraftTitle(value: String) = updateDraft { it.copy(title = value) }
    fun updateDraftRequester(value: String) = updateDraft { it.copy(requesterName = value) }
    fun updateDraftRole(role: RequesterRole) = updateDraft { it.copy(requesterRole = role) }
    fun updateDraftPriority(priority: PriorityType) = updateDraft { it.copy(priority = priority) }
    fun updateDraftSpaceType(type: SpaceType) = updateDraft { it.copy(requestedSpaceType = type) }
    fun updateDraftPreferredSpace(spaceId: String) = updateDraft { it.copy(preferredSpaceId = spaceId) }
    fun updateDraftDay(day: DayOption) = updateDraft { it.copy(dayOfWeek = day) }
    fun updateDraftStart(minutes: Int) = updateDraft { it.copy(startMinutes = minutes) }
    fun updateDraftEnd(minutes: Int) = updateDraft { it.copy(endMinutes = minutes) }
    fun updateDraftCapacity(value: String) = updateDraft { it.copy(attendeeCountText = value) }

    fun toggleDraftEquipment(item: EquipmentItem) {
        updateDraft { current ->
            val next = if (item in current.requiredEquipment) {
                current.requiredEquipment - item
            } else {
                current.requiredEquipment + item
            }
            current.copy(requiredEquipment = next)
        }
    }

    private fun updateDraft(transform: (DraftBookingInput) -> DraftBookingInput) {
        _draft.update(transform)
        _validationErrors.value = emptyList()
    }

    fun prefillForSpace(space: CampusSpace) {
        _draft.update {
            it.copy(
                preferredSpaceId = space.id,
                requestedSpaceType = space.type,
                attendeeCountText = ((space.capacity * 0.8f).roundToInt()).coerceAtLeast(10).toString(),
                requiredEquipment = space.equipment.take(2).toSet()
            )
        }
        _report.value = null
        _aiState.value = AiAdvisorState.Idle
        _validationErrors.value = emptyList()
    }

    fun applyQuickPreset(preset: QuickTestPreset) {
        _draft.value = preset.input
        _validationErrors.value = emptyList()
        evaluateDraft()
    }

    fun evaluateDraft() {
        val current = uiState.value
        when (val validation = SchedulingOptimizer.validateInput(current.draft, current.spaces, current.allBookings)) {
            is ValidationOutcome.Invalid -> {
                _validationErrors.value = validation.errors
                _report.value = null
                _aiState.value = AiAdvisorState.Idle
            }
            is ValidationOutcome.Valid -> {
                _validationErrors.value = emptyList()
                val report = SchedulingOptimizer.evaluateRequest(
                    input = current.draft,
                    attendeeCount = validation.attendeeCount,
                    spaces = current.spaces,
                    existingBookings = current.allBookings
                )
                _report.value = report
                viewModelScope.launch {
                    _aiState.value = AiAdvisorState.Loading
                    _aiState.value = aiAdvisor.getRequestRecommendation(current.draft, report)
                }
            }
        }
    }

    fun commitCandidate(option: CandidateOption, preemptLowerPriority: Boolean) {
        val current = uiState.value
        val draft = current.draft
        val attendees = draft.attendeeCountText.trim().toIntOrNull() ?: return

        viewModelScope.launch {
            var resolvedDelta = 0
            if (preemptLowerPriority && option.canPreemptIds.isNotEmpty()) {
                val displaced = current.allBookings.filter { it.id in option.canPreemptIds }
                displaced.forEach { old ->
                    val reassigned = findCleanAlternativeForExisting(old, current.spaces, current.allBookings + listOf())
                    if (reassigned != null) {
                        repository.saveBooking(
                            old.copy(
                                spaceId = reassigned.space.id,
                                dayOfWeek = reassigned.dayOfWeek,
                                startMinutes = reassigned.startMinutes,
                                endMinutes = reassigned.endMinutes,
                                status = BookingStatus.APPROVED,
                                matchScore = reassigned.score,
                                scoreSummary = "Auto-reassigned from priority override to ${reassigned.space.code}.",
                                conflictReason = null
                            )
                        )
                    } else {
                        repository.saveBooking(
                            old.copy(
                                status = BookingStatus.NEEDS_REVIEW,
                                conflictReason = "Preempted by higher-priority ${draft.priority.label}: ${draft.title}"
                            )
                        )
                    }
                    resolvedDelta++
                }
            } else if (!option.isPreferredMatch && current.optimizationReport?.hasConflict == true) {
                resolvedDelta++
            }

            val finalStatus = if (preemptLowerPriority && option.blockingBookingIds.isEmpty()) {
                BookingStatus.APPROVED
            } else if (option.status == BookingStatus.CONFLICT) {
                BookingStatus.CONFLICT
            } else {
                option.status
            }

            val newBooking = BookingRequest(
                id = "bk_${UUID.randomUUID().toString().take(6)}",
                title = draft.title.trim(),
                requesterName = draft.requesterName.trim(),
                requesterRole = draft.requesterRole,
                spaceId = option.space.id,
                requestedSpaceType = draft.requestedSpaceType,
                dayOfWeek = option.dayOfWeek,
                startMinutes = option.startMinutes,
                endMinutes = option.endMinutes,
                attendeeCount = attendees,
                requiredEquipment = draft.requiredEquipment,
                priority = draft.priority,
                status = finalStatus,
                matchScore = option.score,
                scoreSummary = option.summaryExplanation,
                conflictReason = if (finalStatus == BookingStatus.APPROVED) null else option.conflictSummary
            )
            repository.saveBooking(newBooking)
            if (resolvedDelta > 0) {
                repository.incrementConflictsResolved(resolvedDelta)
            }

            _report.value = null
            _aiState.value = AiAdvisorState.Idle
            _draft.value = DraftBookingInput()
            _bannerMessage.value = "Scheduled '${newBooking.title}' in ${option.space.code} (${option.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(option.startMinutes, option.endMinutes)})"
        }
    }

    fun inspectBooking(booking: BookingRequest) {
        val current = uiState.value
        val others = current.allBookings.filter { it.id != booking.id }
        val alt = findCleanAlternativeForExisting(booking, current.spaces, others)
        _inspection.value = BookingDetailInspection(
            booking = booking,
            bestAlternative = alt,
            aiAdvice = AiAdvisorState.Loading
        )
        viewModelScope.launch {
            val advice = aiAdvisor.getExistingBookingAdvice(booking, current.spaces, current.allBookings)
            _inspection.update { existing ->
                if (existing?.booking?.id == booking.id) {
                    existing.copy(aiAdvice = advice)
                } else existing
            }
        }
    }

    fun closeInspection() {
        _inspection.value = null
    }

    fun applyBestAlternativeForInspection() {
        val detail = _inspection.value ?: return
        val alt = detail.bestAlternative ?: return
        viewModelScope.launch {
            val updated = detail.booking.copy(
                spaceId = alt.space.id,
                dayOfWeek = alt.dayOfWeek,
                startMinutes = alt.startMinutes,
                endMinutes = alt.endMinutes,
                status = BookingStatus.APPROVED,
                matchScore = alt.score,
                scoreSummary = "Optimized to ${alt.space.code}: ${alt.summaryExplanation}",
                conflictReason = null
            )
            repository.saveBooking(updated)
            repository.incrementConflictsResolved(1)
            _inspection.value = null
            _bannerMessage.value = "Resolved '${updated.title}' → ${alt.space.code} (${alt.dayOfWeek.shortLabel} ${TimeFormatters.formatRange(alt.startMinutes, alt.endMinutes)})"
        }
    }

    fun approveWithPriorityOverride(booking: BookingRequest) {
        val current = uiState.value
        viewModelScope.launch {
            val overlaps = current.allBookings.filter { existing ->
                existing.id != booking.id &&
                    existing.status != BookingStatus.RESOLVED &&
                    existing.spaceId == booking.spaceId &&
                    existing.dayOfWeek == booking.dayOfWeek &&
                    existing.startMinutes < booking.endMinutes &&
                    booking.startMinutes < existing.endMinutes
            }

            overlaps.forEach { lower ->
                val alt = findCleanAlternativeForExisting(lower, current.spaces, current.allBookings + booking)
                if (alt != null) {
                    repository.saveBooking(
                        lower.copy(
                            spaceId = alt.space.id,
                            dayOfWeek = alt.dayOfWeek,
                            startMinutes = alt.startMinutes,
                            endMinutes = alt.endMinutes,
                            status = BookingStatus.APPROVED,
                            matchScore = alt.score,
                            scoreSummary = "Reassigned to ${alt.space.code} after ${booking.priority.label} priority override.",
                            conflictReason = null
                        )
                    )
                } else {
                    repository.saveBooking(
                        lower.copy(
                            status = BookingStatus.NEEDS_REVIEW,
                            conflictReason = "Displaced by higher-priority ${booking.title}"
                        )
                    )
                }
            }

            repository.saveBooking(
                booking.copy(
                    status = BookingStatus.APPROVED,
                    matchScore = (booking.matchScore + 16).coerceAtMost(98),
                    scoreSummary = "Approved via ${booking.priority.label} precedence.",
                    conflictReason = null
                )
            )
            repository.incrementConflictsResolved(overlaps.size.coerceAtLeast(1))
            _inspection.value = null
            _bannerMessage.value = "Priority override applied for '${booking.title}'."
        }
    }

    fun deleteBooking(id: String) {
        viewModelScope.launch {
            repository.deleteBooking(id)
            _inspection.value = null
            _bannerMessage.value = "Booking removed from schedule."
        }
    }

    fun resetSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _report.value = null
            _aiState.value = AiAdvisorState.Idle
            _inspection.value = null
            _filters.value = ScheduleFilters()
            _bannerMessage.value = "Sample campus schedule restored."
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    private fun findCleanAlternativeForExisting(
        booking: BookingRequest,
        spaces: List<CampusSpace>,
        others: List<BookingRequest>
    ): CandidateOption? {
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
        val report = SchedulingOptimizer.evaluateRequest(draft, booking.attendeeCount, spaces, others)
        return report.rankedAlternatives.firstOrNull { it.status == BookingStatus.APPROVED }
            ?: report.rankedAlternatives.firstOrNull()
    }
}
