package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BookingInspectionSheet
import com.example.ui.components.CampusTopBar
import com.example.ui.screens.RequestOptimizerScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SpacesScreen
import com.example.ui.theme.CampusSlotTheme
import com.example.viewmodel.CampusViewModel

private enum class CampusTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SCHEDULE("Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    OPTIMIZE("Optimize", Icons.Filled.AutoFixHigh, Icons.Outlined.AutoFixHigh),
    SPACES("Spaces", Icons.Filled.MeetingRoom, Icons.Outlined.MeetingRoom)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusSlotTheme {
                CampusSlotApp()
            }
        }
    }
}

@Composable
fun CampusSlotApp(
    viewModel: CampusViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(CampusTab.SCHEDULE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (activeTab != CampusTab.SCHEDULE) {
        BackHandler {
            activeTab = CampusTab.SCHEDULE
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CampusTopBar(
                onResetSampleData = { viewModel.resetSampleData() }
            )
        },
        bottomBar = {
            NavigationBar {
                CampusTab.entries.forEach { tab ->
                    val isSelected = activeTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                        icon = {
                            val iconVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon
                            if (tab == CampusTab.SCHEDULE && state.analytics.conflictCount > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(state.analytics.conflictCount.toString())
                                        }
                                    }
                                ) {
                                    Icon(iconVector, contentDescription = tab.label)
                                }
                            } else {
                                Icon(iconVector, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                when (activeTab) {
                    CampusTab.SCHEDULE -> ScheduleScreen(
                        state = state,
                        onSearchChange = viewModel::updateSearchQuery,
                        onToggleDay = viewModel::updateDayFilter,
                        onToggleStatus = viewModel::updateStatusFilter,
                        onClearFilters = viewModel::clearFilters,
                        onInspectBooking = viewModel::inspectBooking,
                        onOpenNewRequest = { activeTab = CampusTab.OPTIMIZE }
                    )

                    CampusTab.OPTIMIZE -> RequestOptimizerScreen(
                        state = state,
                        viewModel = viewModel,
                        onBookingCommitted = { activeTab = CampusTab.SCHEDULE }
                    )

                    CampusTab.SPACES -> SpacesScreen(
                        state = state,
                        onRequestSpace = { space ->
                            viewModel.prefillForSpace(space)
                            activeTab = CampusTab.OPTIMIZE
                        }
                    )
                }
            }
        }
    }

    val inspection = state.inspection
    if (inspection != null) {
        val space = state.spaces.find { it.id == inspection.booking.spaceId }
        BookingInspectionSheet(
            inspection = inspection,
            space = space,
            onDismiss = viewModel::closeInspection,
            onApplyBestAlternative = viewModel::applyBestAlternativeForInspection,
            onApplyPriorityOverride = { viewModel.approveWithPriorityOverride(inspection.booking) },
            onDelete = { viewModel.deleteBooking(inspection.booking.id) }
        )
    }
}
