package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.admin.*
import com.example.ui.components.ErrorBanner
import com.example.ui.components.RoboVanceTopBar
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.WorkspaceLoadingCard
import com.example.ui.member.*
import com.example.ui.shared.*
import com.example.ui.teacher.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty

enum class WorkspaceTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Dashboard),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth),
    MESSAGES("Messages", Icons.Rounded.Forum),
    PROFILE("Profile", Icons.Rounded.AccountCircle),
}

@Composable
fun RoboVanceWorkspaceShell(vm: WorkspaceViewModel) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val bootstrapError by vm.bootstrapError.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.consumeToast()
    }

    if (bootstrapError != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
        ) {
            ErrorBanner(message = bootstrapError.orEmpty(), onRetry = { vm.retryBootstrap() })
        }
        return
    }

    val profile = (profileState as? UiState.Success)?.data
    if (profile == null) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            WorkspaceLoadingCard()
        }
        return
    }

    var activeTab by remember { mutableStateOf(WorkspaceTab.HOME) }
    var showNotifications by remember { mutableStateOf(false) }
    var activeAdminModule by remember { mutableStateOf<AdminModule?>(null) }
    var activeMemberSection by remember { mutableStateOf<MemberSection?>(null) }
    var activeTeacherSection by remember { mutableStateOf<TeacherSection?>(null) }

    val inSubScreen = showNotifications || activeAdminModule != null || activeMemberSection != null || activeTeacherSection != null

    val clearSubScreens = {
        showNotifications = false
        activeAdminModule = null
        activeMemberSection = null
        activeTeacherSection = null
    }

    if (inSubScreen) {
        BackHandler { clearSubScreens() }
    } else if (activeTab != WorkspaceTab.HOME) {
        BackHandler { activeTab = WorkspaceTab.HOME }
    }

    val unreadCount = notifications.dataOrEmpty().count { !it.read }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isExpanded = maxWidth >= 600.dp

        val mainScaffold: @Composable (Modifier) -> Unit = { mod ->
            Scaffold(
                modifier = mod,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    when {
                        showNotifications -> SubScreenTopBar("Notifications", "Updates & announcements", onBack = clearSubScreens)
                        activeAdminModule != null -> SubScreenTopBar(activeAdminModule!!.title, activeAdminModule!!.subtitle, onBack = clearSubScreens)
                        activeMemberSection != null -> SubScreenTopBar(activeMemberSection!!.title, "Company Member", onBack = clearSubScreens)
                        activeTeacherSection != null -> SubScreenTopBar(activeTeacherSection!!.title, profile.schoolName.ifBlank { "Teacher Desk" }, onBack = clearSubScreens)
                        else -> RoboVanceTopBar(
                            profile = profile,
                            unreadCount = unreadCount,
                            onNotificationsClick = { showNotifications = true },
                            onProfileClick = {
                                clearSubScreens()
                                activeTab = WorkspaceTab.PROFILE
                            },
                        )
                    }
                },
                bottomBar = {
                    if (!isExpanded && !inSubScreen) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            WorkspaceTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when {
                        showNotifications -> NotificationsScreen(profile, vm)
                        activeAdminModule != null -> RenderAdminModule(activeAdminModule!!, profile, vm)
                        activeMemberSection != null -> RenderMemberSection(activeMemberSection!!, profile, vm)
                        activeTeacherSection != null -> RenderTeacherSection(activeTeacherSection!!, profile, vm)
                        else -> when (activeTab) {
                            WorkspaceTab.HOME -> when (profile.roleType) {
                                UserRoleType.SUPER_ADMIN, UserRoleType.ADMIN ->
                                    AdminDashboardHome(profile, vm) { activeAdminModule = it }
                                UserRoleType.MEMBER ->
                                    MemberDashboardHome(profile, vm) { activeMemberSection = it }
                                UserRoleType.TEACHER ->
                                    TeacherDashboardHome(profile, vm) { activeTeacherSection = it }
                            }
                            WorkspaceTab.CALENDAR -> CalendarEventsScreen(profile, vm)
                            WorkspaceTab.MESSAGES -> MessagesScreen(profile, vm)
                            WorkspaceTab.PROFILE -> ProfileSettingsScreen(profile, vm)
                        }
                    }
                }
            }
        }

        if (isExpanded && !inSubScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(Modifier.height(16.dp))
                    WorkspaceTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
                mainScaffold(Modifier.weight(1f))
            }
        } else {
            mainScaffold(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun RenderAdminModule(module: AdminModule, profile: UserProfile, vm: WorkspaceViewModel) {
    when (module) {
        AdminModule.SCHOOLS -> AdminSchoolsScreen(profile, vm)
        AdminModule.STAFF -> AdminStaffScreen(profile, vm)
        AdminModule.CLASSES -> ClassesScreen(profile, vm)
        AdminModule.CURRICULUM -> CurriculumLibraryScreen(profile, vm)
        AdminModule.PROJECTS -> RoboticsProjectsScreen(profile, vm)
        AdminModule.MATERIALS -> MaterialsLibraryScreen(profile, vm)
        AdminModule.TASKS -> AdminTasksScreen(profile, vm)
        AdminModule.INVENTORY -> AdminInventoryScreen(profile, vm)
        AdminModule.EXPENSES -> AdminExpensesScreen(vm)
        AdminModule.TICKETS -> AdminTicketsScreen(vm)
        AdminModule.ANNOUNCEMENTS -> NotificationsScreen(profile, vm)
        AdminModule.EVENTS -> CalendarEventsScreen(profile, vm)
        AdminModule.REPORTS -> AdminReportsAndLogsScreen(showLogsOnly = false, vm = vm)
        AdminModule.LOGS -> AdminReportsAndLogsScreen(showLogsOnly = true, vm = vm)
    }
}

@Composable
private fun RenderMemberSection(section: MemberSection, profile: UserProfile, vm: WorkspaceViewModel) {
    when (section) {
        MemberSection.TASKS -> MemberTasksScreen(vm)
        MemberSection.VISITS -> MemberVisitsScreen(profile, vm)
        MemberSection.INVENTORY -> MemberInventoryScreen(profile, vm)
        MemberSection.EXPENSES -> MemberExpensesScreen(profile, vm)
    }
}

@Composable
private fun RenderTeacherSection(section: TeacherSection, profile: UserProfile, vm: WorkspaceViewModel) {
    when (section) {
        TeacherSection.CLASSES -> ClassesScreen(profile, vm)
        TeacherSection.CURRICULUM -> CurriculumLibraryScreen(profile, vm)
        TeacherSection.PROJECTS -> RoboticsProjectsScreen(profile, vm)
        TeacherSection.MATERIALS -> MaterialsLibraryScreen(profile, vm)
        TeacherSection.ATTENDANCE -> AttendanceScreen(vm)
        TeacherSection.STUDENTS -> StudentsScreen(profile, vm)
        TeacherSection.SUPPORT -> TeacherSupportScreen(profile, vm)
    }
}
