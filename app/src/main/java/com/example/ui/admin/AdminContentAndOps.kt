package com.example.ui.admin

import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty

@Composable
fun AdminTasksScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val tasks = vm.tasks.collectAsStateWithLifecycle().value.dataOrEmpty()
    val users = vm.allUsers.collectAsStateWithLifecycle().value.dataOrEmpty()
    val schools = vm.schools.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Rounded.AddTask, null) },
                text = { Text("Assign Task") },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tasks.isEmpty()) {
                item {
                    EmptyStateView(Icons.Rounded.TaskAlt, "No Tasks Assigned", "Assign field visits, kit deliveries, or setup tasks to company members.")
                }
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
                        Text("Assignee: ${task.assignedToName.ifBlank { task.assignedTo }} • Due: ${task.deadline.ifBlank { "Flexible" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall)
                        if (task.notes.isNotBlank()) Text("Update: ${task.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var deadline by remember { mutableStateOf("2026-12-30") }
        val assignees = users.ifEmpty { listOf(profile) }
        var selectedIdx by remember { mutableStateOf(0) }
        val targetSchool = schools.firstOrNull()
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Assign Staff Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Task Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Instructions") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(deadline, { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Assign To:", style = MaterialTheme.typography.labelLarge)
                    assignees.take(4).forEachIndexed { idx, u ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedIdx == idx, onClick = { selectedIdx = idx })
                            Text("${u.fullName} (${u.roleType.label})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = assignees[selectedIdx]
                        vm.perform("Task assigned to ${target.fullName}") {
                            vm.ops.assignTask(title, desc, target.userId, target.fullName, targetSchool?.id.orEmpty(), targetSchool?.name.orEmpty(), deadline, profile)
                        }
                        showCreate = false
                    },
                    enabled = title.trim().length >= 2,
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminInventoryScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val itemsList = vm.inventory.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add Stock") },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (itemsList.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.Inventory2, "Inventory Empty", "Add Arduino boards, ESP32 kits, sensors, motors, and jumper wires.") }
            }
            items(itemsList, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text("${item.category} • Qty: ${item.quantity} • ${item.sku}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(
                                text = if (item.catalogItem) item.condition else item.requestStatus,
                                tone = when {
                                    item.condition == "DAMAGED" || item.requestStatus == "REJECTED" -> BadgeTone.DANGER
                                    item.requestStatus == "PENDING" || item.quantity <= item.minThreshold -> BadgeTone.AMBER
                                    else -> BadgeTone.GREEN
                                },
                            )
                        }
                        if (!item.catalogItem && item.requestedByName.isNotBlank()) {
                            Text("Requested by: ${item.requestedByName}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.requestStatus == ApprovalStatus.PENDING.name) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { vm.perform("Request approved") { vm.ops.reviewInventoryRequest(item.id, ApprovalStatus.APPROVED) } }) { Text("Approve") }
                                OutlinedButton(onClick = { vm.perform("Request rejected") { vm.ops.reviewInventoryRequest(item.id, ApprovalStatus.REJECTED) } }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Robotics Kits") }
        var qty by remember { mutableStateOf("10") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Inventory Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Component Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(qty, { qty = it.filter(Char::isDigit) }, label = { Text("Quantity") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Inventory stock added") {
                        vm.ops.addInventoryItem(name, category, qty.toLongOrNull() ?: 1L, "GOOD", true, notes, profile)
                    }
                    showAdd = false
                }, enabled = name.trim().length >= 2) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminExpensesScreen(vm: WorkspaceViewModel) {
    val expenses = vm.expenses.collectAsStateWithLifecycle().value.dataOrEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (expenses.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.ReceiptLong, "No Expense Claims", "Staff reimbursements submitted by company members will appear here.") }
        }
        items(expenses, key = { it.id }) { claim ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("₹${"%.2f".format(claim.amount)} • ${claim.category}", style = MaterialTheme.typography.titleMedium)
                            Text("By: ${claim.memberName.ifBlank { claim.memberId }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
                    if (claim.statusType == ApprovalStatus.PENDING) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.perform("Expense approved") { vm.ops.reviewExpense(claim.id, ApprovalStatus.APPROVED) } }) { Text("Approve") }
                            OutlinedButton(onClick = { vm.perform("Expense rejected") { vm.ops.reviewExpense(claim.id, ApprovalStatus.REJECTED) } }) { Text("Reject") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminTicketsScreen(vm: WorkspaceViewModel) {
    val tickets = vm.tickets.collectAsStateWithLifecycle().value.dataOrEmpty()
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tickets.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.SupportAgent, "All Caught Up", "No teacher support tickets or kit replacement requests yet.") }
        }
        items(tickets, key = { it.id }) { ticket ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                            Text("${ticket.categoryType.label} • ${ticket.teacherName} (${ticket.schoolName})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(
                            ticket.statusType.label,
                            when (ticket.statusType) {
                                TicketStatus.RESOLVED -> BadgeTone.GREEN
                                TicketStatus.IN_PROGRESS -> BadgeTone.BLUE
                                TicketStatus.OPEN -> BadgeTone.AMBER
                            },
                        )
                    }
                    if (ticket.description.isNotBlank()) Text(ticket.description, style = MaterialTheme.typography.bodySmall)
                    if (ticket.adminReply.isNotBlank()) Text("Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedButton(onClick = { replyingTicket = ticket }) { Text("Respond / Update Status") }
                }
            }
        }
    }

    replyingTicket?.let { t ->
        var reply by remember(t.id) { mutableStateOf(t.adminReply) }
        var status by remember(t.id) { mutableStateOf(t.statusType) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text("Update Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TicketStatus.entries.forEach { s ->
                            FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label) })
                        }
                    }
                    OutlinedTextField(reply, { reply = it }, label = { Text("Reply to Teacher") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Ticket updated") { vm.ops.updateTicket(t.id, status, reply, t.teacherId) }
                    replyingTicket = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { replyingTicket = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminReportsAndLogsScreen(showLogsOnly: Boolean, vm: WorkspaceViewModel) {
    val context = LocalContext.current
    val users = vm.allUsers.collectAsStateWithLifecycle().value.dataOrEmpty()
    val schools = vm.schools.collectAsStateWithLifecycle().value.dataOrEmpty()
    val classes = vm.classes.collectAsStateWithLifecycle().value.dataOrEmpty()
    val tasks = vm.tasks.collectAsStateWithLifecycle().value.dataOrEmpty()
    val attendance = vm.attendance.collectAsStateWithLifecycle().value.dataOrEmpty()
    val logs = vm.activityLogs.collectAsStateWithLifecycle().value.dataOrEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!showLogsOnly) {
            item {
                val present = attendance.sumOf { it.presentCount }
                val total = present + attendance.sumOf { it.absentCount }
                val rate = if (total > 0) "${(present * 100 / total)}%" else "—"
                val doneTasks = tasks.count { it.status == TaskStatus.COMPLETED.name }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricStatCard("Active Schools", "${schools.count { it.status == SchoolStatus.ACTIVE.name }}", Icons.Rounded.Domain, false, null, Modifier.weight(1f))
                        MetricStatCard("Attendance Rate", rate, Icons.Rounded.FactCheck, true, null, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricStatCard("Completed Tasks", "$doneTasks/${tasks.size}", Icons.Rounded.TaskAlt, true, null, Modifier.weight(1f))
                        MetricStatCard("Active Classes", "${classes.count { !it.archived }}", Icons.Rounded.CastForEducation, false, null, Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val csv = buildString {
                                appendLine("Section,Metric,Value")
                                appendLine("Users,Total,${users.size}")
                                appendLine("Users,Admins,${users.count { it.roleType.isStaffAdmin }}")
                                appendLine("Users,Members,${users.count { it.roleType == UserRoleType.MEMBER }}")
                                appendLine("Users,Teachers,${users.count { it.roleType == UserRoleType.TEACHER }}")
                                appendLine("Schools,Total,${schools.size}")
                                appendLine("Classes,Total,${classes.size}")
                                appendLine("Tasks,Completed,$doneTasks")
                                appendLine("Attendance,Average,$rate")
                            }
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, "Robo Vance Company Report")
                                putExtra(Intent.EXTRA_TEXT, csv)
                            }
                            context.startActivity(Intent.createChooser(share, "Export CSV Report"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Export Summary Report (CSV)")
                    }
                }
            }
        }
        item { SectionHeader("Audit Activity Logs (${logs.size})") }
        if (logs.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.History, "No Activity Recorded", "Key workspace actions are logged automatically here.") }
        }
        items(logs.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        StatusBadge(log.targetType.ifBlank { "SYS" }, BadgeTone.NEUTRAL)
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                    Text("By: ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
