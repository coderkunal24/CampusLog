package com.example.model

enum class SpaceType(val label: String, val shortLabel: String) {
    LECTURE_HALL("Lecture Hall", "Lecture"),
    COMPUTER_LAB("Computer Lab", "CS Lab"),
    WET_SCIENCE_LAB("Science Lab", "Sci Lab"),
    SEMINAR_ROOM("Seminar Room", "Seminar"),
    AUDITORIUM("Auditorium", "Auditorium"),
    MAKER_STUDIO("Maker Studio", "Maker")
}

enum class EquipmentItem(val label: String) {
    PROJECTOR("4K Projector"),
    WORKSTATIONS("Lab PCs (40)"),
    GPU_CLUSTER("GPU Workstations"),
    LAB_INSTRUMENTS("Lab Instruments"),
    WHITEBOARD("Smart Whiteboard"),
    VIDEO_CONF("Video Conferencing")
}

enum class PriorityType(
    val label: String,
    val rank: Int,
    val baseBonus: Int
) {
    ACADEMIC_EXAM("Academic / Exam", rank = 3, baseBonus = 30),
    CLUB_WORKSHOP("Club / Workshop", rank = 2, baseBonus = 18),
    GENERAL_MEETING("General Meeting", rank = 1, baseBonus = 8)
}

enum class RequesterRole(val label: String) {
    FACULTY("Faculty"),
    LAB_COORDINATOR("Lab Coordinator"),
    CLUB_LEAD("Club Lead"),
    STUDENT("Student")
}

enum class BookingStatus(val label: String) {
    APPROVED("Approved"),
    CONFLICT("Conflict"),
    NEEDS_REVIEW("Needs Review"),
    RESOLVED("Resolved")
}

enum class DayOption(val label: String, val shortLabel: String, val order: Int) {
    MON("Monday", "Mon", 1),
    TUE("Tuesday", "Tue", 2),
    WED("Wednesday", "Wed", 3),
    THU("Thursday", "Thu", 4),
    FRI("Friday", "Fri", 5),
    SAT("Saturday", "Sat", 6)
}

data class CampusSpace(
    val id: String,
    val code: String,
    val name: String,
    val building: String,
    val type: SpaceType,
    val capacity: Int,
    val equipment: Set<EquipmentItem>,
    val openMinutes: Int = 8 * 60,
    val closeMinutes: Int = 21 * 60
)

data class BookingRequest(
    val id: String,
    val title: String,
    val requesterName: String,
    val requesterRole: RequesterRole,
    val spaceId: String,
    val requestedSpaceType: SpaceType,
    val dayOfWeek: DayOption,
    val startMinutes: Int,
    val endMinutes: Int,
    val attendeeCount: Int,
    val requiredEquipment: Set<EquipmentItem>,
    val priority: PriorityType,
    val status: BookingStatus,
    val matchScore: Int,
    val scoreSummary: String,
    val conflictReason: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DraftBookingInput(
    val title: String = "",
    val requesterName: String = "",
    val requesterRole: RequesterRole = RequesterRole.CLUB_LEAD,
    val preferredSpaceId: String = "",
    val requestedSpaceType: SpaceType = SpaceType.COMPUTER_LAB,
    val dayOfWeek: DayOption = DayOption.TUE,
    val startMinutes: Int = 14 * 60,
    val endMinutes: Int = 16 * 60,
    val attendeeCountText: String = "32",
    val requiredEquipment: Set<EquipmentItem> = setOf(EquipmentItem.PROJECTOR, EquipmentItem.WORKSTATIONS),
    val priority: PriorityType = PriorityType.CLUB_WORKSHOP
)

data class ScoreFactor(
    val label: String,
    val delta: Int,
    val detail: String,
    val isPositive: Boolean
)

data class CandidateOption(
    val space: CampusSpace,
    val dayOfWeek: DayOption,
    val startMinutes: Int,
    val endMinutes: Int,
    val score: Int,
    val status: BookingStatus,
    val isPreferredMatch: Boolean,
    val canPreemptIds: List<String>,
    val blockingBookingIds: List<String>,
    val conflictSummary: String?,
    val factors: List<ScoreFactor>,
    val summaryExplanation: String
)

data class OptimizationReport(
    val primaryEvaluation: CandidateOption,
    val rankedAlternatives: List<CandidateOption>,
    val overallVerdict: String,
    val hasConflict: Boolean,
    val isSuboptimalFit: Boolean
)

data class AnalyticsSummary(
    val utilizationRatePercent: Int,
    val activeBookingsCount: Int,
    val conflictCount: Int,
    val reviewCount: Int,
    val conflictsResolvedCount: Int
)

data class QuickTestPreset(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val input: DraftBookingInput
)

object TimeFormatters {
    fun formatMinutes(minutes: Int): String {
        val h = (minutes / 60).coerceIn(0, 23)
        val m = (minutes % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }

    fun formatRange(startMinutes: Int, endMinutes: Int): String =
        "${formatMinutes(startMinutes)}–${formatMinutes(endMinutes)}"

    val timeSlotOptions: List<Int> = (7..22).flatMap { hour ->
        if (hour == 22) listOf(hour * 60) else listOf(hour * 60, hour * 60 + 30)
    }
}
