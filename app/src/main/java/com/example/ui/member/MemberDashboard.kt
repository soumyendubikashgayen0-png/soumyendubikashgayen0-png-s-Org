package com.example.ui.member

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty

enum class MemberSection(val title: String) {
    TASKS("My Tasks"),
    VISITS("School Visits"),
    INVENTORY("Inventory & Kits"),
    EXPENSES("Expense Claims"),
}

@Composable
fun MemberDashboardHome(
    profile: UserProfile,
    vm: WorkspaceViewModel,
    onOpenSection: (MemberSection) -> Unit,
) {
    val tasks = vm.tasks.collectAsStateWithLifecycle().value.dataOrEmpty()
    val schools = vm.schools.collectAsStateWithLifecycle().value.dataOrEmpty()
    val visits = vm.visits.collectAsStateWithLifecycle().value.dataOrEmpty()
    val events = vm.events.collectAsStateWithLifecycle().value.dataOrEmpty()
    val expenses = vm.expenses.collectAsStateWithLifecycle().value.dataOrEmpty()
    val pendingTasks = tasks.count { it.status == TaskStatus.PENDING.name || it.status == TaskStatus.IN_PROGRESS.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BrandHeroBanner(
                greeting = "Hello, ${profile.fullName.substringBefore(" ")}",
                headline = "Field Operations Workspace",
                badge = "MEMBER • ${profile.department.ifBlank { "STAFF" }.uppercase()}",
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard("Pending Tasks", "$pendingTasks", Icons.Rounded.TaskAlt, false, { onOpenSection(MemberSection.TASKS) }, Modifier.weight(1f))
                    MetricStatCard("Active Schools", "${schools.size}", Icons.Rounded.Domain, true, { onOpenSection(MemberSection.VISITS) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard("School Visits", "${visits.size}", Icons.Rounded.PinDrop, true, { onOpenSection(MemberSection.VISITS) }, Modifier.weight(1f))
                    MetricStatCard("Upcoming Events", "${events.size}", Icons.Rounded.Event, false, null, Modifier.weight(1f))
                }
            }
        }
        item { SectionHeader("Workspace Modules") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardActionCard("My Tasks", "Accept, update & submit work", Icons.Rounded.TaskAlt, false, "$pendingTasks open", "member_tasks_card", { onOpenSection(MemberSection.TASKS) }, Modifier.weight(1f))
                    DashboardActionCard("School Visits", "Log visits, notes & photos", Icons.Rounded.PinDrop, true, "${visits.size} logs", "member_visits_card", { onOpenSection(MemberSection.VISITS) }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardActionCard("Inventory", "Request kits & report damage", Icons.Rounded.Inventory2, true, null, "member_inventory_card", { onOpenSection(MemberSection.INVENTORY) }, Modifier.weight(1f))
                    DashboardActionCard("Expenses", "Submit claims & receipts", Icons.Rounded.ReceiptLong, false, "${expenses.size} claims", "member_expenses_card", { onOpenSection(MemberSection.EXPENSES) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun MemberTasksScreen(vm: WorkspaceViewModel) {
    val tasks = vm.tasks.collectAsStateWithLifecycle().value.dataOrEmpty()
    var activeTask by remember { mutableStateOf<StaffTask?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.TaskAlt, "No Tasks Assigned", "When an admin assigns tasks, they will appear here with deadlines.") }
        }
        items(tasks, key = { it.id }) { task ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusBadge(
                            task.statusType.label,
                            when (task.statusType) {
                                TaskStatus.COMPLETED -> BadgeTone.GREEN
                                TaskStatus.IN_PROGRESS -> BadgeTone.BLUE
                                TaskStatus.OVERDUE -> BadgeTone.DANGER
                                TaskStatus.PENDING -> BadgeTone.AMBER
                            },
                        )
                    }
                    if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall)
                    Text("School: ${task.schoolName.ifBlank { "General" }} • Deadline: ${task.deadline.ifBlank { "Flexible" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (task.notes.isNotBlank()) Text("Notes: ${task.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    if (task.statusType != TaskStatus.COMPLETED) {
                        Button(onClick = { activeTask = task }, shape = RoundedCornerShape(10.dp)) { Text("Update Progress") }
                    }
                }
            }
        }
    }

    activeTask?.let { task ->
        var status by remember(task.id) { mutableStateOf(if (task.statusType == TaskStatus.PENDING) TaskStatus.IN_PROGRESS else task.statusType) }
        var notes by remember(task.id) { mutableStateOf(task.notes) }
        var photoUri by remember(task.id) { mutableStateOf(task.attachmentUri) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) photoUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { activeTask = null },
            title = { Text("Update Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED).forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Work Notes / Summary") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri.isBlank()) "Attach Photo" else "Photo Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Task status updated") { vm.ops.updateTaskProgress(task.id, status, notes, photoUri) }
                    activeTask = null
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { activeTask = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun MemberVisitsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val visits = vm.visits.collectAsStateWithLifecycle().value.dataOrEmpty()
    val schools = vm.schools.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAdd = true }, icon = { Icon(Icons.Rounded.AddLocationAlt, null) }, text = { Text("Log Visit") })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (visits.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.PinDrop, "No School Visits Logged", "Record meeting notes, visit purpose, and photos from partner school visits.") }
            }
            items(visits, key = { it.id }) { visit ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(visit.schoolName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(visit.status, BadgeTone.GREEN)
                        }
                        Text("${visit.visitDate} • ${visit.purpose}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        if (visit.notes.isNotBlank()) Text(visit.notes, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var schoolName by remember { mutableStateOf(schools.firstOrNull()?.name.orEmpty()) }
        var date by remember { mutableStateOf("2026-12-18") }
        var purpose by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var photoUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) photoUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Submit School Visit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(schoolName, { schoolName = it }, label = { Text("School Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(date, { date = it }, label = { Text("Visit Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(purpose, { purpose = it }, label = { Text("Purpose *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Meeting Notes") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (photoUri.isBlank()) "Attach Visit Photo" else "Photo Selected ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val matched = schools.firstOrNull { it.name.equals(schoolName.trim(), true) }
                    vm.perform("School visit submitted") {
                        vm.ops.submitSchoolVisit(matched?.id.orEmpty(), schoolName.trim(), date, purpose, notes, photoUri, profile)
                    }
                    showAdd = false
                }, enabled = purpose.trim().length >= 2) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun MemberInventoryScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val itemsList = vm.inventory.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showRequest by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showRequest = true }, icon = { Icon(Icons.Rounded.AddShoppingCart, null) }, text = { Text("Request Kit") })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (itemsList.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.Inventory2, "No Inventory Items", "Catalog stock and your robotics kit requests will appear here.") }
            }
            items(itemsList, key = { it.id }) { item ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text("${item.category} • Qty: ${item.quantity}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(
                            if (item.catalogItem) item.condition else "Request: ${item.requestStatus}",
                            if (item.requestStatus == "PENDING") BadgeTone.AMBER else BadgeTone.GREEN,
                        )
                    }
                }
            }
        }
    }

    if (showRequest) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("2") }
        var notes by remember { mutableStateOf("") }
        var damaged by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showRequest = false },
            title = { Text("Request Kit / Report Damage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Component / Kit Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, label = { Text("Quantity") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = damaged, onCheckedChange = { damaged = it })
                        Text("Report damaged / missing part")
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("Reason / School Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Kit request sent to Admin") {
                        vm.ops.addInventoryItem(name, "Kit Request", qty.toLongOrNull() ?: 1L, if (damaged) "DAMAGED" else "GOOD", false, notes, profile)
                    }
                    showRequest = false
                }, enabled = name.trim().length >= 2) { Text("Submit Request") }
            },
            dismissButton = { TextButton(onClick = { showRequest = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun MemberExpensesScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val expenses = vm.expenses.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showAdd = true }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("New Expense") })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (expenses.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.ReceiptLong, "No Expenses Submitted", "Submit travel, hardware, or school visit expenses with receipts.") }
            }
            items(expenses, key = { it.id }) { claim ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("₹${"%.2f".format(claim.amount)} • ${claim.category}", style = MaterialTheme.typography.titleMedium)
                            StatusBadge(
                                claim.statusType.label,
                                when (claim.statusType) {
                                    ApprovalStatus.APPROVED -> BadgeTone.GREEN
                                    ApprovalStatus.REJECTED -> BadgeTone.DANGER
                                    ApprovalStatus.PENDING -> BadgeTone.AMBER
                                },
                            )
                        }
                        if (claim.description.isNotBlank()) Text(claim.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var amount by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Travel") }
        var description by remember { mutableStateOf("") }
        var receiptUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) receiptUri = uri.toString()
        }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Submit Expense Claim") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(amount, { amount = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Amount (₹) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Details") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(if (receiptUri.isBlank()) "Attach Receipt Image" else "Receipt Selected ✓")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = amount.toDoubleOrNull() ?: 0.0
                    vm.perform("Expense claim submitted") {
                        vm.ops.submitExpense(value, category, description, receiptUri, profile)
                    }
                    showAdd = false
                }, enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}
