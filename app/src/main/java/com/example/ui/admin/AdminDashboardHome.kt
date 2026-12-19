package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty

enum class AdminModule(val title: String, val subtitle: String, val icon: ImageVector, val accentGreen: Boolean = false) {
    SCHOOLS("Schools", "Approve & assign partner schools", Icons.Rounded.Domain),
    STAFF("Users & Roles", "Admins, members & teacher access", Icons.Rounded.ManageAccounts, true),
    CLASSES("Classes", "Active Grade 3–12 cohorts", Icons.Rounded.CastForEducation),
    CURRICULUM("Curriculum", "Publish class-wise lessons", Icons.Rounded.MenuBook, true),
    PROJECTS("Projects", "Robotics builds & code library", Icons.Rounded.PrecisionManufacturing),
    MATERIALS("Materials", "PPT, PDF & worksheet center", Icons.Rounded.FolderOpen, true),
    TASKS("Tasks", "Assign & track member tasks", Icons.Rounded.TaskAlt),
    INVENTORY("Inventory", "Stock & kit request approvals", Icons.Rounded.Inventory2, true),
    EXPENSES("Expenses", "Approve staff expense claims", Icons.Rounded.ReceiptLong),
    TICKETS("Support", "Resolve teacher kit tickets", Icons.Rounded.SupportAgent, true),
    ANNOUNCEMENTS("Broadcast", "Announcements to roles/all", Icons.Rounded.Campaign),
    EVENTS("Calendar", "Training, visits & deadlines", Icons.Rounded.CalendarMonth, true),
    REPORTS("Reports", "Analytics & CSV export", Icons.Rounded.Analytics),
    LOGS("Activity Logs", "Company-wide audit trail", Icons.Rounded.History, true),
}

@Composable
fun AdminDashboardHome(
    profile: UserProfile,
    vm: WorkspaceViewModel,
    onOpenModule: (AdminModule) -> Unit,
) {
    val users by vm.allUsers.collectAsStateWithLifecycle()
    val schools by vm.schools.collectAsStateWithLifecycle()
    val classes by vm.classes.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val expenses by vm.expenses.collectAsStateWithLifecycle()
    val tickets by vm.tickets.collectAsStateWithLifecycle()
    val inventory by vm.inventory.collectAsStateWithLifecycle()
    val curriculum by vm.curriculum.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val userList = users.dataOrEmpty()
    val schoolList = schools.dataOrEmpty()
    val classList = classes.dataOrEmpty()
    val projectList = projects.dataOrEmpty()
    val pendingSchools = schoolList.count { it.status == SchoolStatus.PENDING.name }
    val pendingExpenses = expenses.dataOrEmpty().count { it.status == ApprovalStatus.PENDING.name }
    val openTickets = tickets.dataOrEmpty().count { it.status != TicketStatus.RESOLVED.name }
    val pendingInventory = inventory.dataOrEmpty().count { it.requestStatus == ApprovalStatus.PENDING.name }

    val adminsCount = userList.count { it.roleType.isStaffAdmin }
    val membersCount = userList.count { it.roleType == UserRoleType.MEMBER }
    val teachersCount = userList.count { it.roleType == UserRoleType.TEACHER }

    val isSuper = profile.roleType == UserRoleType.SUPER_ADMIN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BrandHeroBanner(
                greeting = "Welcome back, ${profile.fullName.substringBefore(" ")}",
                headline = if (isSuper) "Super Admin Command Center" else "Admin Operations Hub",
                badge = if (isSuper) "SUPER ADMIN • UNRESTRICTED" else "ADMIN • OPERATIONS",
            )
        }

        if (users is UiState.Error) {
            item { ErrorBanner((users as UiState.Error).message) }
        }

        // Starter catalog one-tap setup when workspace is brand new
        if (curriculum.dataOrEmpty().isEmpty() && projectList.isEmpty() && inventory.dataOrEmpty().isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Initialize Starter Catalog",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                "Load Class 3–12 sample curriculum, robotics projects, and hardware SKUs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                        Button(
                            onClick = {
                                vm.perform("Starter robotics catalog initialized.") {
                                    vm.seeder.initializeStarterCatalog(profile)
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("seed_catalog_button"),
                        ) {
                            Text("Load")
                        }
                    }
                }
            }
        }

        // KPI Grid (6 metrics matching prompt)
        item {
            SectionHeader("Company Overview")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard("Total Admins", "$adminsCount", Icons.Rounded.AdminPanelSettings, false, { onOpenModule(AdminModule.STAFF) }, Modifier.weight(1f))
                    MetricStatCard("Company Staff", "$membersCount", Icons.Rounded.Groups, true, { onOpenModule(AdminModule.STAFF) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard("Teachers", "$teachersCount", Icons.Rounded.School, true, { onOpenModule(AdminModule.STAFF) }, Modifier.weight(1f))
                    MetricStatCard("Schools", "${schoolList.size}", Icons.Rounded.Domain, false, { onOpenModule(AdminModule.SCHOOLS) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard("Total Classes", "${classList.size}", Icons.Rounded.CastForEducation, false, { onOpenModule(AdminModule.CLASSES) }, Modifier.weight(1f))
                    MetricStatCard("Active Projects", "${projectList.size}", Icons.Rounded.PrecisionManufacturing, true, { onOpenModule(AdminModule.PROJECTS) }, Modifier.weight(1f))
                }
            }
        }

        // Actionable Approvals Summary
        if (pendingSchools + pendingExpenses + openTickets + pendingInventory > 0) {
            item {
                SectionHeader("Needs Review")
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (pendingSchools > 0) ApprovalRow(Icons.Rounded.Domain, "$pendingSchools school request(s) awaiting approval") { onOpenModule(AdminModule.SCHOOLS) }
                        if (pendingInventory > 0) ApprovalRow(Icons.Rounded.Inventory2, "$pendingInventory kit request(s) pending review") { onOpenModule(AdminModule.INVENTORY) }
                        if (pendingExpenses > 0) ApprovalRow(Icons.Rounded.ReceiptLong, "$pendingExpenses expense claim(s) pending approval") { onOpenModule(AdminModule.EXPENSES) }
                        if (openTickets > 0) ApprovalRow(Icons.Rounded.SupportAgent, "$openTickets open support ticket(s)") { onOpenModule(AdminModule.TICKETS) }
                    }
                }
            }
        }

        item {
            SectionHeader("Management Modules")
        }

        val modules = if (isSuper) AdminModule.entries else AdminModule.entries.filter { it != AdminModule.LOGS }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(2).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowItems.forEach { mod ->
                            DashboardActionCard(
                                title = mod.title,
                                subtitle = mod.subtitle,
                                icon = mod.icon,
                                accentGreen = mod.accentGreen,
                                testTag = "admin_mod_${mod.name.lowercase()}",
                                onClick = { onOpenModule(mod) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
