package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CampusSampleData
import com.example.model.BookingStatus
import com.example.model.CandidateOption
import com.example.model.DayOption
import com.example.model.EquipmentItem
import com.example.model.PriorityType
import com.example.model.QuickTestPreset
import com.example.model.RequesterRole
import com.example.model.SpaceType
import com.example.model.TimeFormatters
import com.example.ui.components.AiAdvisoryCard
import com.example.ui.components.ScorePill
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSemanticColors
import com.example.viewmodel.CampusUiState
import com.example.viewmodel.CampusViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestOptimizerScreen(
    state: CampusUiState,
    viewModel: CampusViewModel,
    onBookingCommitted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val draft = state.draft

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "One-Click Test Scenarios",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(CampusSampleData.quickTestPresets, key = { it.id }) { preset ->
                        PresetCard(
                            preset = preset,
                            onClick = { viewModel.applyQuickPreset(preset) }
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Submit Room / Lab Request",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = viewModel::updateDraftTitle,
                        label = { Text("Event or Session Title *") },
                        placeholder = { Text("e.g. ML Lab Midterm / Robotics Workshop") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.requesterName,
                            onValueChange = viewModel::updateDraftRequester,
                            label = { Text("Requester *") },
                            placeholder = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("request_name_input")
                        )
                        OutlinedTextField(
                            value = draft.attendeeCountText,
                            onValueChange = viewModel::updateDraftCapacity,
                            label = { Text("Seats *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("request_capacity_input")
                        )
                    }

                    Text("Requester Role", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RequesterRole.entries.forEach { role ->
                            FilterChip(
                                selected = draft.requesterRole == role,
                                onClick = { viewModel.updateDraftRole(role) },
                                label = { Text(role.label) }
                            )
                        }
                    }

                    Text(
                        "Priority Tier (Exam > Club > General)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PriorityType.entries.forEach { prio ->
                            FilterChip(
                                selected = draft.priority == prio,
                                onClick = { viewModel.updateDraftPriority(prio) },
                                label = { Text(prio.label) },
                                modifier = Modifier.testTag("priority_chip_${prio.name.lowercase()}")
                            )
                        }
                    }

                    Text("Target Space Type", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpaceType.entries.forEach { type ->
                            FilterChip(
                                selected = draft.requestedSpaceType == type,
                                onClick = { viewModel.updateDraftSpaceType(type) },
                                label = { Text(type.shortLabel) }
                            )
                        }
                    }

                    PreferredRoomDropdown(
                        spaces = state.spaces,
                        selectedSpaceId = draft.preferredSpaceId,
                        onSelectSpace = viewModel::updateDraftPreferredSpace
                    )

                    Text("Day & Time Window", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DayOption.entries) { day ->
                            FilterChip(
                                selected = draft.dayOfWeek == day,
                                onClick = { viewModel.updateDraftDay(day) },
                                label = { Text(day.shortLabel) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeSlotDropdown(
                            label = "Start Time",
                            selectedMinutes = draft.startMinutes,
                            onSelect = viewModel::updateDraftStart,
                            modifier = Modifier.weight(1f)
                        )
                        TimeSlotDropdown(
                            label = "End Time",
                            selectedMinutes = draft.endMinutes,
                            onSelect = viewModel::updateDraftEnd,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Required Equipment", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EquipmentItem.entries.forEach { eq ->
                            val selected = eq in draft.requiredEquipment
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleDraftEquipment(eq) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                } else null,
                                label = { Text(eq.label) }
                            )
                        }
                    }

                    if (state.validationErrors.isNotEmpty()) {
                        Surface(
                            color = semantic.conflictBg,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("validation_error_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = semantic.conflictFg,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Please fix the following:",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = semantic.conflictFg
                                    )
                                }
                                state.validationErrors.forEach { err ->
                                    Text(
                                        text = "• $err",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.conflictFg
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.evaluateDraft() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("analyze_request_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyze Conflict & Rank Options")
                    }
                }
            }
        }

        item {
            AnimatedVisibility(visible = state.optimizationReport != null) {
                val report = state.optimizationReport ?: return@AnimatedVisibility
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryEvaluationCard(
                        verdict = report.overallVerdict,
                        primary = report.primaryEvaluation,
                        onBookClean = {
                            viewModel.commitCandidate(report.primaryEvaluation, preemptLowerPriority = false)
                            onBookingCommitted()
                        },
                        onPreemptAndBook = {
                            viewModel.commitCandidate(report.primaryEvaluation, preemptLowerPriority = true)
                            onBookingCommitted()
                        }
                    )

                    AiAdvisoryCard(aiState = state.aiState)

                    if (report.rankedAlternatives.isNotEmpty()) {
                        Text(
                            text = "Ranked Alternative Rooms & Slots",
                            style = MaterialTheme.typography.titleLarge
                        )
                        report.rankedAlternatives.forEach { alt ->
                            AlternativeOptionCard(
                                option = alt,
                                onApply = {
                                    viewModel.commitCandidate(alt, preemptLowerPriority = false)
                                    onBookingCommitted()
                                }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PresetCard(
    preset: QuickTestPreset,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
        modifier = Modifier
            .width(210.dp)
            .testTag("preset_${preset.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = preset.badge.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = preset.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PreferredRoomDropdown(
    spaces: List<com.example.model.CampusSpace>,
    selectedSpaceId: String,
    onSelectSpace: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = spaces.find { it.id == selectedSpaceId }
    val labelText = selected?.let { "${it.code} • ${it.name} (${it.capacity} seats)" }
        ?: "Auto-Select Best Matching Space"

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Room: $labelText",
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Auto-Select Best Matching Space") },
                onClick = {
                    onSelectSpace("")
                    expanded = false
                }
            )
            spaces.forEach { space ->
                DropdownMenuItem(
                    text = { Text("${space.code} — ${space.name} (${space.capacity} seats)") },
                    onClick = {
                        onSelectSpace(space.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun TimeSlotDropdown(
    label: String,
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "$label: ${TimeFormatters.formatMinutes(selectedMinutes)}",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TimeFormatters.timeSlotOptions.forEach { mins ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = TimeFormatters.formatMinutes(mins),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    onClick = {
                        onSelect(mins)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PrimaryEvaluationCard(
    verdict: String,
    primary: CandidateOption,
    onBookClean: () -> Unit,
    onPreemptAndBook: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("primary_evaluation_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status = primary.status)
                ScorePill(score = primary.score)
            }

            Text(
                text = "${primary.space.code} • ${primary.space.name}",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "${primary.dayOfWeek.label} ${TimeFormatters.formatRange(primary.startMinutes, primary.endMinutes)} • Capacity ${primary.space.capacity} seats",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = verdict,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Score Breakdown", style = MaterialTheme.typography.titleSmall)
                primary.factors.forEach { factor ->
                    val deltaText = if (factor.delta >= 0) "+${factor.delta}" else "${factor.delta}"
                    val color = if (factor.isPositive) semantic.approvedFg else semantic.conflictFg
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = factor.label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = factor.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                    }
                }
            }

            if (primary.canPreemptIds.isNotEmpty() && primary.blockingBookingIds.isEmpty()) {
                Button(
                    onClick = onPreemptAndBook,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preempt_and_book_button")
                ) {
                    Text("Approve Priority Override & Reassign Lower Slot")
                }
            }

            if (primary.blockingBookingIds.isEmpty() && primary.canPreemptIds.isEmpty()) {
                Button(
                    onClick = onBookClean,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_primary_booking_button")
                ) {
                    Text(
                        if (primary.status == BookingStatus.APPROVED) "Confirm & Book ${primary.space.code}"
                        else "Book with Review Flag"
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onBookClean,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log as Conflict for Coordinator Review")
                }
            }
        }
    }
}

@Composable
private fun AlternativeOptionCard(
    option: CandidateOption,
    onApply: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${option.space.code} • ${option.space.name}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${option.dayOfWeek.label} ${TimeFormatters.formatRange(option.startMinutes, option.endMinutes)} • ${option.space.capacity} seats",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                ScorePill(score = option.score)
            }
            Text(
                text = option.summaryExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onApply,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("book_alternative_${option.space.code}_${option.startMinutes}")
            ) {
                Text("Select & Book This Slot")
            }
        }
    }
}
