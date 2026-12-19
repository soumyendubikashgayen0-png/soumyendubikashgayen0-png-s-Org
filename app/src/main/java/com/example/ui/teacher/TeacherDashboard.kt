package com.example.ui.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SchoolStatus
import com.example.data.UserProfile
import com.example.ui.components.BrandHeroBanner
import com.example.ui.components.DashboardActionCard
import com.example.ui.components.SectionHeader
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty

enum class TeacherSection(val title: String, val subtitle: String, val icon: ImageVector, val accentGreen: Boolean = false) {
    CLASSES("MY CLASSES", "Grades 3–12 cohorts", Icons.Rounded.CastForEducation),
    CURRICULUM("CURRICULUM", "Class-wise robotics units", Icons.Rounded.MenuBook, true),
    PROJECTS("ROBOTICS PROJECTS", "Wiring, code & guides", Icons.Rounded.PrecisionManufacturing),
    MATERIALS("PPT & PDF LIBRARY", "Slides, docs & worksheets", Icons.Rounded.FolderOpen, true),
    ATTENDANCE("ATTENDANCE", "Mark & review sheets", Icons.Rounded.FactCheck),
    STUDENTS("STUDENT MANAGEMENT", "Class rosters & search", Icons.Rounded.Groups, true),
    SUPPORT("SUPPORT", "Kits, parts & tech help", Icons.Rounded.SupportAgent),
}

@Composable
fun TeacherDashboardHome(
    profile: UserProfile,
    vm: WorkspaceViewModel,
    onOpenSection: (TeacherSection) -> Unit,
) {
    val classes = vm.classes.collectAsStateWithLifecycle().value.dataOrEmpty()
    val students = vm.students.collectAsStateWithLifecycle().value.dataOrEmpty()
    val curriculum = vm.curriculum.collectAsStateWithLifecycle().value.dataOrEmpty()
    val projects = vm.projects.collectAsStateWithLifecycle().value.dataOrEmpty()
    val materials = vm.materials.collectAsStateWithLifecycle().value.dataOrEmpty()
    val tickets = vm.tickets.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showSchoolRequest by remember { mutableStateOf(false) }
    var showActivateId by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            BrandHeroBanner(
                greeting = profile.schoolName.ifBlank { "Robo Vance Partner School" },
                headline = "Teacher Robotics Desk",
                badge = "TEACHER • ${profile.employeeId}",
            )
        }

        if (profile.claimedInviteKey.isBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Have an Admin-Issued Teacher ID?", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Enter your ID & Invite Code to link your assigned school and role automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showActivateId = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier.testTag("teacher_activate_id_button"),
                        ) {
                            Text("Activate")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader("Quick Modules")
        }

        item {
            val badgeFor = { sec: TeacherSection ->
                when (sec) {
                    TeacherSection.CLASSES -> "${classes.count { !it.archived }} active"
                    TeacherSection.CURRICULUM -> "${curriculum.size} lessons"
                    TeacherSection.PROJECTS -> "${projects.size} builds"
                    TeacherSection.MATERIALS -> "${materials.size} files"
                    TeacherSection.STUDENTS -> "${students.size} roster"
                    TeacherSection.SUPPORT -> "${tickets.size} tickets"
                    TeacherSection.ATTENDANCE -> null
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TeacherSection.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { sec ->
                            DashboardActionCard(
                                title = sec.title,
                                subtitle = sec.subtitle,
                                icon = sec.icon,
                                accentGreen = sec.accentGreen,
                                badgeText = badgeFor(sec),
                                testTag = "teacher_${sec.name.lowercase()}_card",
                                onClick = { onOpenSection(sec) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Need to register a new school?", style = MaterialTheme.typography.titleSmall)
                        Text("Submit details for Admin approval to receive an RV-SCH ID.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showSchoolRequest = true },
                        modifier = Modifier.testTag("request_school_button"),
                    ) {
                        Text("Request")
                    }
                }
            }
        }
    }

    if (showActivateId) {
        com.example.ui.shared.ActivateIssuedIdDialog(
            vm = vm,
            onDismiss = { showActivateId = false },
        )
    }

    if (showSchoolRequest) {
        var name by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        var adminName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSchoolRequest = false },
            title = { Text("Request New School") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("School Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("School Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Contact Phone / Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(adminName, { adminName = it }, label = { Text("Principal / Admin Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.perform("School request sent for Admin approval") {
                            vm.ops.saveSchool(name, address, contact, adminName, SchoolStatus.PENDING, profile)
                        }
                        showSchoolRequest = false
                    },
                    enabled = name.trim().length >= 2,
                ) { Text("Submit Request") }
            },
            dismissButton = { TextButton(onClick = { showSchoolRequest = false }) { Text("Cancel") } },
        )
    }
}
