package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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

@Composable
fun ClassesScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val classes = vm.classes.collectAsStateWithLifecycle().value.dataOrEmpty()
    val schools = vm.schools.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("New Class") },
                modifier = Modifier.testTag("create_class_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (classes.isEmpty()) {
                item {
                    EmptyStateView(
                        Icons.Rounded.CastForEducation,
                        "No Classes Yet",
                        "Create robotics classes from Class 3 to Class 12 with unique RV-CLS IDs.",
                        "Create First Class",
                        { showCreate = true },
                    )
                }
            }
            items(classes, key = { it.id }) { cls ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(cls.name, style = MaterialTheme.typography.titleMedium)
                                Text("${cls.classCode} • Class ${cls.level} • ${cls.studentCount} students", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(if (cls.archived) "Archived" else "Active", if (cls.archived) BadgeTone.NEUTRAL else BadgeTone.GREEN)
                        }
                        if (cls.projectType.isNotBlank() || cls.schoolName.isNotBlank()) {
                            Text(listOf(cls.schoolName, cls.projectType).filter { it.isNotBlank() }.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            vm.perform(if (cls.archived) "Class restored" else "Class archived") {
                                vm.ops.toggleClassArchive(cls.id, !cls.archived)
                            }
                        }) {
                            Text(if (cls.archived) "Restore Class" else "Archive Class")
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var level by remember { mutableStateOf(6) }
        var projectType by remember { mutableStateOf("Arduino Robotics") }
        val defaultSchool = schools.firstOrNull()
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Robotics Class") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Class Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Class Level (3–12)", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (3..12).forEach { lvl ->
                            FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text("$lvl") })
                        }
                    }
                    OutlinedTextField(projectType, { projectType = it }, label = { Text("Project Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Class created with unique RV-CLS ID") {
                        vm.ops.createClass(name, level, projectType, defaultSchool?.id ?: profile.schoolId, defaultSchool?.name ?: profile.schoolName, profile)
                    }
                    showCreate = false
                }, enabled = name.trim().length >= 2) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun StudentsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val students = vm.students.collectAsStateWithLifecycle().value.dataOrEmpty()
    val classes = vm.classes.collectAsStateWithLifecycle().value.dataOrEmpty().filter { !it.archived }
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }

    val filtered = students.filter {
        search.isBlank() || it.name.contains(search, true) || it.rollNumber.contains(search, true)
    }

    Scaffold(
        floatingActionButton = {
            if (classes.isNotEmpty()) {
                ExtendedFloatingActionButton(onClick = { showAdd = true }, icon = { Icon(Icons.Rounded.PersonAdd, null) }, text = { Text("Add Student") })
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text("Search students by name or roll #") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        Icons.Rounded.Groups,
                        if (classes.isEmpty()) "Create a Class First" else "No Students Yet",
                        if (classes.isEmpty()) "Add a class under MY CLASSES before adding students to the roster." else "Tap Add Student to build your class roster.",
                    )
                }
            }
            items(filtered, key = { it.id }) { s ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            Text("Roll ${s.rollNumber} • ${s.className}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (s.guardianContact.isNotBlank()) StatusBadge(s.guardianContact, BadgeTone.BLUE)
                    }
                }
            }
        }
    }

    if (showAdd && classes.isNotEmpty()) {
        var name by remember { mutableStateOf("") }
        var roll by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        var clsIdx by remember { mutableStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(roll, { roll = it }, label = { Text("Roll Number *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Guardian Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Assign Class", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.forEachIndexed { i, c ->
                            FilterChip(selected = clsIdx == i, onClick = { clsIdx = i }, label = { Text(c.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Student added to roster") { vm.ops.addStudent(name, roll, classes[clsIdx], contact, profile) }
                    showAdd = false
                }, enabled = name.isNotBlank() && roll.isNotBlank()) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AttendanceScreen(vm: WorkspaceViewModel) {
    val classes = vm.classes.collectAsStateWithLifecycle().value.dataOrEmpty().filter { !it.archived }
    val students = vm.students.collectAsStateWithLifecycle().value.dataOrEmpty()
    val history = vm.attendance.collectAsStateWithLifecycle().value.dataOrEmpty()

    var selectedClassId by remember(classes) { mutableStateOf(classes.firstOrNull()?.id.orEmpty()) }
    var date by remember { mutableStateOf("2026-12-18") }
    val presentMap = remember { mutableStateMapOf<String, Boolean>() }

    val activeClass = classes.firstOrNull { it.id == selectedClassId }
    val roster = students.filter { it.classId == selectedClassId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (classes.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.FactCheck, "No Classes Available", "Create a class and add students to start taking attendance.") }
            return@LazyColumn
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                classes.forEach { c ->
                    FilterChip(selected = c.id == selectedClassId, onClick = { selectedClassId = c.id }, label = { Text(c.name) })
                }
            }
        }
        item {
            OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        if (roster.isEmpty()) {
            item { EmptyStateView(Icons.Rounded.Groups, "Class Roster Empty", "Add students to ${activeClass?.name ?: "this class"} first.") }
        } else {
            items(roster, key = { it.id }) { s ->
                val isPresent = presentMap[s.id] ?: true
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            Text("Roll ${s.rollNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilterChip(
                            selected = isPresent,
                            onClick = { presentMap[s.id] = !isPresent },
                            label = { Text(if (isPresent) "Present" else "Absent") },
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        activeClass?.let { cls ->
                            val presentIds = roster.filter { presentMap[it.id] ?: true }.map { it.id }
                            val absentIds = roster.filter { !(presentMap[it.id] ?: true) }.map { it.id }
                            vm.perform("Attendance saved (${presentIds.size} Present, ${absentIds.size} Absent)") {
                                vm.ops.saveAttendance(cls, date.trim(), presentIds, absentIds)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) { Text("Save Attendance Sheet") }
            }
        }
        if (history.isNotEmpty()) {
            item { SectionHeader("Recent History") }
            items(history.sortedByDescending { it.date }, key = { it.id }) { rec ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${rec.className} • ${rec.date}", style = MaterialTheme.typography.titleSmall)
                            Text("${rec.presentCount} Present, ${rec.absentCount} Absent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge("Saved", BadgeTone.GREEN)
                    }
                }
            }
        }
    }
}

@Composable
fun TeacherSupportScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val tickets = vm.tickets.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showCreate = true }, icon = { Icon(Icons.Rounded.SupportAgent, null) }, text = { Text("New Ticket") })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tickets.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.SupportAgent, "No Support Tickets", "Report damaged robotics kits, missing components, or ask technical questions.") }
            }
            items(tickets, key = { it.id }) { ticket ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(
                                ticket.statusType.label,
                                when (ticket.statusType) {
                                    TicketStatus.RESOLVED -> BadgeTone.GREEN
                                    TicketStatus.IN_PROGRESS -> BadgeTone.BLUE
                                    TicketStatus.OPEN -> BadgeTone.AMBER
                                },
                            )
                        }
                        Text(ticket.categoryType.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        if (ticket.description.isNotBlank()) Text(ticket.description, style = MaterialTheme.typography.bodySmall)
                        if (ticket.adminReply.isNotBlank()) Text("Admin Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var category by remember { mutableStateOf(TicketCategory.DAMAGED_KIT) }
        var subject by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Submit Support Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TicketCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                        }
                    }
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Describe the issue") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Support ticket submitted") { vm.ops.createSupportTicket(category, subject, desc, profile) }
                    showCreate = false
                }, enabled = subject.trim().length >= 2) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}
