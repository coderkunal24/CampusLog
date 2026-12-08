package com.example.data

import com.example.model.BookingRequest
import com.example.model.BookingStatus
import com.example.model.CampusSpace
import com.example.model.DayOption
import com.example.model.DraftBookingInput
import com.example.model.EquipmentItem
import com.example.model.PriorityType
import com.example.model.QuickTestPreset
import com.example.model.RequesterRole
import com.example.model.SpaceType

object CampusSampleData {

    val initialSpaces: List<CampusSpace> = listOf(
        CampusSpace(
            id = "space_lh_101",
            code = "LH-101",
            name = "Turing Lecture Auditorium",
            building = "Innovation Hall",
            type = SpaceType.AUDITORIUM,
            capacity = 120,
            equipment = setOf(
                EquipmentItem.PROJECTOR,
                EquipmentItem.VIDEO_CONF,
                EquipmentItem.WHITEBOARD
            )
        ),
        CampusSpace(
            id = "space_lab_302",
            code = "LAB-302",
            name = "AI & GPU Systems Lab",
            building = "Computing Block B",
            type = SpaceType.COMPUTER_LAB,
            capacity = 40,
            equipment = setOf(
                EquipmentItem.PROJECTOR,
                EquipmentItem.WORKSTATIONS,
                EquipmentItem.GPU_CLUSTER,
                EquipmentItem.WHITEBOARD
            )
        ),
        CampusSpace(
            id = "space_lab_204",
            code = "LAB-204",
            name = "Networks & Software Lab",
            building = "Computing Block A",
            type = SpaceType.COMPUTER_LAB,
            capacity = 36,
            equipment = setOf(
                EquipmentItem.PROJECTOR,
                EquipmentItem.WORKSTATIONS,
                EquipmentItem.WHITEBOARD
            )
        ),
        CampusSpace(
            id = "space_chem_110",
            code = "SCI-110",
            name = "Analytical Bio-Chem Lab",
            building = "Science Pavilion",
            type = SpaceType.WET_SCIENCE_LAB,
            capacity = 28,
            equipment = setOf(
                EquipmentItem.LAB_INSTRUMENTS,
                EquipmentItem.PROJECTOR,
                EquipmentItem.WHITEBOARD
            )
        ),
        CampusSpace(
            id = "space_sem_205",
            code = "SEM-205",
            name = "Collaboration Seminar Studio",
            building = "Academic Commons",
            type = SpaceType.SEMINAR_ROOM,
            capacity = 24,
            equipment = setOf(
                EquipmentItem.PROJECTOR,
                EquipmentItem.WHITEBOARD,
                EquipmentItem.VIDEO_CONF
            )
        ),
        CampusSpace(
            id = "space_mk_108",
            code = "MK-108",
            name = "Robotics Maker Studio",
            building = "Engineering Annex",
            type = SpaceType.MAKER_STUDIO,
            capacity = 30,
            equipment = setOf(
                EquipmentItem.LAB_INSTRUMENTS,
                EquipmentItem.WORKSTATIONS,
                EquipmentItem.WHITEBOARD
            )
        )
    )

    val initialBookings: List<BookingRequest> = listOf(
        BookingRequest(
            id = "bk_101",
            title = "CS-401 Distributed Systems Midterm",
            requesterName = "Dr. Priya Nair",
            requesterRole = RequesterRole.FACULTY,
            spaceId = "space_lab_302",
            requestedSpaceType = SpaceType.COMPUTER_LAB,
            dayOfWeek = DayOption.MON,
            startMinutes = 9 * 60,
            endMinutes = 11 * 60,
            attendeeCount = 36,
            requiredEquipment = setOf(EquipmentItem.WORKSTATIONS, EquipmentItem.PROJECTOR),
            priority = PriorityType.ACADEMIC_EXAM,
            status = BookingStatus.APPROVED,
            matchScore = 97,
            scoreSummary = "90% seat fit, Academic/Exam priority, all lab PCs verified."
        ),
        BookingRequest(
            id = "bk_102",
            title = "Open Source Club Kickoff Sync",
            requesterName = "Aarav Mehta",
            requesterRole = RequesterRole.CLUB_LEAD,
            spaceId = "space_lab_302",
            requestedSpaceType = SpaceType.COMPUTER_LAB,
            dayOfWeek = DayOption.TUE,
            startMinutes = 14 * 60,
            endMinutes = 16 * 60,
            attendeeCount = 26,
            requiredEquipment = setOf(EquipmentItem.PROJECTOR, EquipmentItem.WHITEBOARD),
            priority = PriorityType.GENERAL_MEETING,
            status = BookingStatus.APPROVED,
            matchScore = 76,
            scoreSummary = "65% seat fit; GPU workstations underutilized for general meeting."
        ),
        BookingRequest(
            id = "bk_103",
            title = "Competitive Coding Bootcamp",
            requesterName = "Prof. Elena Vance",
            requesterRole = RequesterRole.CLUB_LEAD,
            spaceId = "space_lab_302",
            requestedSpaceType = SpaceType.COMPUTER_LAB,
            dayOfWeek = DayOption.MON,
            startMinutes = 9 * 60 + 30,
            endMinutes = 11 * 60 + 30,
            attendeeCount = 34,
            requiredEquipment = setOf(EquipmentItem.WORKSTATIONS, EquipmentItem.PROJECTOR),
            priority = PriorityType.CLUB_WORKSHOP,
            status = BookingStatus.CONFLICT,
            matchScore = 52,
            scoreSummary = "Blocked by CS-401 Midterm (Academic/Exam) in LAB-302.",
            conflictReason = "Time overlap with CS-401 Distributed Systems Midterm (09:00–11:00) in LAB-302."
        ),
        BookingRequest(
            id = "bk_104",
            title = "Robotics Club Weekly Standup",
            requesterName = "Maya Lin",
            requesterRole = RequesterRole.STUDENT,
            spaceId = "space_lh_101",
            requestedSpaceType = SpaceType.AUDITORIUM,
            dayOfWeek = DayOption.WED,
            startMinutes = 16 * 60,
            endMinutes = 17 * 60 + 30,
            attendeeCount = 16,
            requiredEquipment = setOf(EquipmentItem.PROJECTOR),
            priority = PriorityType.GENERAL_MEETING,
            status = BookingStatus.NEEDS_REVIEW,
            matchScore = 54,
            scoreSummary = "Wasted capacity penalty: 16/120 seats (13%). Recommend shifting to SEM-205.",
            conflictReason = "Suboptimal seat utilization (104 unused seats in LH-101)."
        ),
        BookingRequest(
            id = "bk_105",
            title = "Organic Spectroscopy Assessment",
            requesterName = "Dr. Samuel Osei",
            requesterRole = RequesterRole.FACULTY,
            spaceId = "space_chem_110",
            requestedSpaceType = SpaceType.WET_SCIENCE_LAB,
            dayOfWeek = DayOption.THU,
            startMinutes = 10 * 60,
            endMinutes = 12 * 60,
            attendeeCount = 24,
            requiredEquipment = setOf(EquipmentItem.LAB_INSTRUMENTS, EquipmentItem.WHITEBOARD),
            priority = PriorityType.ACADEMIC_EXAM,
            status = BookingStatus.APPROVED,
            matchScore = 96,
            scoreSummary = "86% seat fit, full lab instruments & Academic/Exam priority."
        ),
        BookingRequest(
            id = "bk_106",
            title = "IEEE Embedded Firmware Workshop",
            requesterName = "Rohan Kulkarni",
            requesterRole = RequesterRole.CLUB_LEAD,
            spaceId = "space_mk_108",
            requestedSpaceType = SpaceType.MAKER_STUDIO,
            dayOfWeek = DayOption.FRI,
            startMinutes = 13 * 60,
            endMinutes = 15 * 60,
            attendeeCount = 26,
            requiredEquipment = setOf(EquipmentItem.LAB_INSTRUMENTS, EquipmentItem.WORKSTATIONS),
            priority = PriorityType.CLUB_WORKSHOP,
            status = BookingStatus.APPROVED,
            matchScore = 89,
            scoreSummary = "87% seat fit in Maker Studio with hardware benches."
        ),
        BookingRequest(
            id = "bk_107",
            title = "Design Thinking Ideation Jam",
            requesterName = "Sofia Alvarez",
            requesterRole = RequesterRole.CLUB_LEAD,
            spaceId = "space_sem_205",
            requestedSpaceType = SpaceType.SEMINAR_ROOM,
            dayOfWeek = DayOption.FRI,
            startMinutes = 10 * 60,
            endMinutes = 12 * 60,
            attendeeCount = 20,
            requiredEquipment = setOf(EquipmentItem.WHITEBOARD, EquipmentItem.VIDEO_CONF),
            priority = PriorityType.CLUB_WORKSHOP,
            status = BookingStatus.APPROVED,
            matchScore = 88,
            scoreSummary = "83% seat fit with Video Conferencing and smart whiteboard."
        )
    )

    val quickTestPresets: List<QuickTestPreset> = listOf(
        QuickTestPreset(
            id = "preset_exam_conflict",
            badge = "Priority Override",
            title = "AI Practical vs Club Sync",
            subtitle = "Tests conflict in LAB-302 Tue 14:00–16:00",
            input = DraftBookingInput(
                title = "Deep Learning Practical Exam",
                requesterName = "Dr. Kavita Rao",
                requesterRole = RequesterRole.FACULTY,
                preferredSpaceId = "space_lab_302",
                requestedSpaceType = SpaceType.COMPUTER_LAB,
                dayOfWeek = DayOption.TUE,
                startMinutes = 14 * 60,
                endMinutes = 16 * 60,
                attendeeCountText = "34",
                requiredEquipment = setOf(EquipmentItem.GPU_CLUSTER, EquipmentItem.WORKSTATIONS, EquipmentItem.PROJECTOR),
                priority = PriorityType.ACADEMIC_EXAM
            )
        ),
        QuickTestPreset(
            id = "preset_wasted_cap",
            badge = "Seat Waste Penalty",
            title = "Small Team in Auditorium",
            subtitle = "14 attendees in 120-seat LH-101",
            input = DraftBookingInput(
                title = "Hackathon Logistics Briefing",
                requesterName = "Noah Chen",
                requesterRole = RequesterRole.CLUB_LEAD,
                preferredSpaceId = "space_lh_101",
                requestedSpaceType = SpaceType.AUDITORIUM,
                dayOfWeek = DayOption.THU,
                startMinutes = 15 * 60,
                endMinutes = 16 * 60 + 30,
                attendeeCountText = "14",
                requiredEquipment = setOf(EquipmentItem.PROJECTOR, EquipmentItem.VIDEO_CONF),
                priority = PriorityType.GENERAL_MEETING
            )
        ),
        QuickTestPreset(
            id = "preset_missing_gear",
            badge = "Equipment Mismatch",
            title = "GPU Workshop in Seminar",
            subtitle = "Missing GPU Cluster & Lab PCs",
            input = DraftBookingInput(
                title = "CUDA Kernel Optimization Bootcamp",
                requesterName = "Zara Patel",
                requesterRole = RequesterRole.CLUB_LEAD,
                preferredSpaceId = "space_sem_205",
                requestedSpaceType = SpaceType.COMPUTER_LAB,
                dayOfWeek = DayOption.WED,
                startMinutes = 11 * 60,
                endMinutes = 13 * 60,
                attendeeCountText = "22",
                requiredEquipment = setOf(EquipmentItem.GPU_CLUSTER, EquipmentItem.WORKSTATIONS, EquipmentItem.PROJECTOR),
                priority = PriorityType.CLUB_WORKSHOP
            )
        )
    )
}
