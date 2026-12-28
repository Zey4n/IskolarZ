package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.CalculatorTab
import com.example.ui.screens.CurriculumTab
import com.example.ui.screens.DashboardTab
import com.example.ui.screens.GradesTab
import com.example.ui.screens.LaunchOnboardingScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.IskolarZViewModel
import com.example.viewmodel.ProfileUiState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                val viewModel: IskolarZViewModel = viewModel()
                val profileState by viewModel.profileUiState.collectAsStateWithLifecycle()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (profileState is ProfileUiState.Ready) {
                            BottomNavigationBar(
                                currentTab = viewModel.currentTab,
                                onTabSelected = { viewModel.currentTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(innerPadding)
                    ) {
                        when (val state = profileState) {
                            ProfileUiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                                }
                            }

                            ProfileUiState.NeedsOnboarding -> {
                                LaunchOnboardingScreen(
                                    profile = null,
                                    onSaveProfile = { nickname, track, startYear ->
                                        viewModel.saveProfile(nickname, track, startYear)
                                        viewModel.currentTab = 0
                                    },
                                    onEnterDashboard = {
                                        viewModel.currentTab = 0
                                    },
                                    viewModel = viewModel
                                )
                            }

                            is ProfileUiState.Ready -> {
                                val dashboardScrollState = rememberScrollState()
                                val gradesListState = rememberLazyListState()
                                val curriculumListState = rememberLazyListState()
                                val calculatorListState = rememberLazyListState()

                                Crossfade(
                                    targetState = viewModel.currentTab,
                                    animationSpec = tween(durationMillis = 110),
                                    label = "main_tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        0 -> DashboardTab(
                                            viewModel = viewModel,
                                            profile = state.profile,
                                            scrollState = dashboardScrollState
                                        )
                                        1 -> GradesTab(
                                            viewModel = viewModel,
                                            profile = state.profile,
                                            listState = gradesListState
                                        )
                                        2 -> CurriculumTab(
                                            viewModel = viewModel,
                                            profile = state.profile,
                                            listState = curriculumListState
                                        )
                                        3 -> CalculatorTab(
                                            viewModel = viewModel,
                                            profile = state.profile,
                                            listState = calculatorListState
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class NavItem(val index: Int, val label: String, val icon: ImageVector)

@Composable
fun BottomNavigationBar(currentTab: Int, onTabSelected: (Int) -> Unit) {
    val items = remember {
        listOf(
            NavItem(0, "Dashboard", Icons.Default.Dashboard),
            NavItem(1, "Grades", Icons.Default.Assessment),
            NavItem(2, "Curriculum", Icons.AutoMirrored.Filled.ListAlt),
            NavItem(3, "Calculator", Icons.Default.Calculate)
        )
    }
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        items.forEach { item ->
            val isSelected = currentTab == item.index
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(item.index) },
                icon = {
                    Icon(
                        item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    indicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            )
        }
    }
}
