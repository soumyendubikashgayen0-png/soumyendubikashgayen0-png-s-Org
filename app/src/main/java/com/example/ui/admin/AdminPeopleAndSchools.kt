package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty
import java.util.Locale

private fun copyText(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private fun shareInviteCredentials(
    context: Context,
    fullName: String,
    roleLabel: String,
    employeeId: String,
    inviteCode: String,
    schoolName: String,
) {
    val schoolLine = if (schoolName.isNotBlank()) "School: $schoolName\n" else ""
    val body = buildString {
        appendLine("Welcome to ROBO VANCE!")
        appendLine("Your $roleLabel account is ready.")
        appendLine()
        appendLine("Name: $fullName")
        if (schoolLine.isNotEmpty()) append(schoolLine)
        appendLine("Admin-Issued ID: $employeeId")
        appendLine("Invite / Access Code: $inviteCode")
        appendLine()
        append("Open the Robo Vance app → select \"Teacher / Staff ID\" → enter both values and tap \"Verify & Sign in with Google\".")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Robo Vance Login ID: $employeeId")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(intent, "Share Robo Vance Login Details"))
}

@Composable
fun AdminSchoolsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val schoolsState by vm.schools.collectAsStateWithLifecycle()
    val schools = schoolsState.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreate = true },
                icon = { Icon(Icons.Rounded.AddBusiness, null) },
                text = { Text("Add School") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_school_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (schools.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Domain,
                        title = "No Schools Yet",
                        message = "Register partner schools to generate unique RV-SCH IDs and assign teachers.",
                        actionLabel = "Add First School",
                        onAction = { showCreate = true },
                    )
                }
            }
            items(schools, key = { it.id }) { school ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(school.name, style = MaterialTheme.typography.titleMedium)
                                Text("${school.schoolCode} • ${school.adminName.ifBlank { "No school admin" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(
                                text = school.statusType.label,
                                tone = when (school.statusType) {
                                    SchoolStatus.ACTIVE -> BadgeTone.GREEN
                                    SchoolStatus.PENDING -> BadgeTone.AMBER
                                    SchoolStatus.INACTIVE -> BadgeTone.NEUTRAL
                                },
                            )
                        }
                        if (school.address.isNotBlank()) Text(school.address, style = MaterialTheme.typography.bodySmall)
                        if (school.contactDetails.isNotBlank()) Text("Contact: ${school.contactDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (school.statusType != SchoolStatus.ACTIVE) {
                                Button(
                                    onClick = {
                                        vm.perform("Approved ${school.name}") {
                                            vm.ops.updateSchoolStatus(school.id, SchoolStatus.ACTIVE, profile)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) { Text("Approve") }
                            }
                            if (school.statusType == SchoolStatus.ACTIVE) {
                                OutlinedButton(
                                    onClick = {
                                        vm.perform("Marked ${school.name} inactive") {
                                            vm.ops.updateSchoolStatus(school.id, SchoolStatus.INACTIVE, profile)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) { Text("Deactivate") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        var adminName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Register Partner School") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("School Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Contact Phone / Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(adminName, { adminName = it }, label = { Text("School Administrator") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.perform("School created with unique RV-SCH ID") {
                            vm.ops.saveSchool(name, address, contact, adminName, SchoolStatus.ACTIVE, profile)
                        }
                        showCreate = false
                    },
                    enabled = name.trim().length >= 2,
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AdminStaffScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val context = LocalContext.current
    val usersState by vm.allUsers.collectAsStateWithLifecycle()
    val invitesState by vm.invites.collectAsStateWithLifecycle()
    val claimsState by vm.inviteClaims.collectAsStateWithLifecycle()
    val schoolsState by vm.schools.collectAsStateWithLifecycle()
    val lastIssued by vm.lastIssuedInvite.collectAsStateWithLifecycle()

    val users = usersState.dataOrEmpty()
    val invites = invitesState.dataOrEmpty()
    val claimsByKey = remember(claimsState) {
        claimsState.dataOrEmpty().associateBy { it.id }
    }
    val schools = schoolsState.dataOrEmpty()
    var showInvite by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showInvite = true },
                icon = { Icon(Icons.Rounded.PersonAdd, null) },
                text = { Text("Create Account") },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("create_invite_fab"),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("Active Workspace Users (${users.size})") }
            if (users.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Groups,
                        title = "No Registered Users",
                        message = "Active Google Sign-In users appear here. Create role invitations below.",
                    )
                }
            }
            items(users, key = { it.id }) { u ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                                Text("${u.employeeId} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusBadge(
                                text = u.roleType.label,
                                tone = when (u.roleType) {
                                    UserRoleType.SUPER_ADMIN -> BadgeTone.BLUE
                                    UserRoleType.ADMIN -> BadgeTone.BLUE
                                    UserRoleType.MEMBER -> BadgeTone.GREEN
                                    UserRoleType.TEACHER -> BadgeTone.AMBER
                                },
                            )
                        }
                        if (u.department.isNotBlank() || u.schoolName.isNotBlank()) {
                            Text(
                                listOf(u.department, u.schoolName).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val canEdit = profile.roleType == UserRoleType.SUPER_ADMIN || u.roleType != UserRoleType.SUPER_ADMIN
                        if (canEdit && u.userId != profile.userId) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingUser = u }) { Text("Edit Role & Access") }
                                if (!u.active) StatusBadge("Deactivated", BadgeTone.DANGER)
                            }
                        }
                    }
                }
            }

            if (invites.isNotEmpty()) {
                item { SectionHeader("Issued Login IDs & Invites (${invites.size})") }
                items(invites.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { inv ->
                    val claimKey = "${inv.employeeId.uppercase(Locale.US)}_${inv.inviteCode.uppercase(Locale.US)}"
                    val liveStatus = claimsByKey[claimKey]?.status ?: inv.status
                    val statusTone = when (liveStatus) {
                        "ACCEPTED" -> BadgeTone.GREEN
                        "DEACTIVATED" -> BadgeTone.DANGER
                        else -> BadgeTone.AMBER
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        listOf(inv.roleType.label, inv.schoolName, inv.email).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusBadge(
                                    text = if (liveStatus == "ACCEPTED") "Claimed" else if (liveStatus == "DEACTIVATED") "Revoked" else "Pending",
                                    tone = statusTone,
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(inv.employeeId, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (inv.inviteCode.isNotBlank()) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("INVITE CODE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(inv.inviteCode, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }

                            if (liveStatus == "PENDING" && inv.inviteCode.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            copyText(context, "Robo Vance Invite", "ID: ${inv.employeeId} | Code: ${inv.inviteCode}")
                                            vm.showToast("Copied ${inv.employeeId} & code.")
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).testTag("copy_invite_${inv.employeeId}"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy", maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            shareInviteCredentials(
                                                context = context,
                                                fullName = inv.fullName,
                                                roleLabel = inv.roleType.label,
                                                employeeId = inv.employeeId,
                                                inviteCode = inv.inviteCode,
                                                schoolName = inv.schoolName,
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).testTag("share_invite_${inv.employeeId}"),
                                    ) {
                                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share", maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = {
                                            vm.perform("Revoked ${inv.employeeId}") {
                                                vm.repository.updateInviteStatus(inv, "DEACTIVATED")
                                            }
                                        },
                                        modifier = Modifier.testTag("revoke_invite_${inv.employeeId}"),
                                    ) {
                                        Icon(Icons.Rounded.Block, contentDescription = "Revoke invite", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInvite) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var dept by remember { mutableStateOf("") }
        var responsibilities by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(UserRoleType.TEACHER) }
        var selectedSchool by remember { mutableStateOf(schools.firstOrNull()) }
        val allowedRoles = if (profile.roleType == UserRoleType.SUPER_ADMIN) {
            listOf(UserRoleType.ADMIN, UserRoleType.MEMBER, UserRoleType.TEACHER)
        } else {
            listOf(UserRoleType.MEMBER, UserRoleType.TEACHER)
        }
        AlertDialog(
            onDismissRequest = { showInvite = false },
            title = { Text("Create Login ID & Invite") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("invite_name_input"))
                    OutlinedTextField(email, { email = it }, label = { Text("Email Address *") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("invite_email_input"))
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Role", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        allowedRoles.forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role },
                                label = { Text(role.label.substringBefore(" ")) },
                            )
                        }
                    }
                    if (selectedRole == UserRoleType.TEACHER && schools.isNotEmpty()) {
                        Text("Assign School", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            schools.forEach { school ->
                                FilterChip(
                                    selected = selectedSchool?.id == school.id,
                                    onClick = { selectedSchool = school },
                                    label = { Text(school.name, maxLines = 1) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(dept, { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(responsibilities, { responsibilities = it }, label = { Text("Responsibilities") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.createInviteWithCredentials(
                            fullName = name,
                            email = email,
                            phone = phone,
                            role = selectedRole,
                            department = dept,
                            responsibilities = responsibilities,
                            schoolId = if (selectedRole == UserRoleType.TEACHER) selectedSchool?.id.orEmpty() else "",
                            schoolName = if (selectedRole == UserRoleType.TEACHER) selectedSchool?.name.orEmpty() else "",
                            actor = profile,
                        )
                        showInvite = false
                    },
                    enabled = name.trim().isNotEmpty() && email.contains("@"),
                    modifier = Modifier.testTag("issue_invite_submit_button"),
                ) { Text("Generate ID") }
            },
            dismissButton = { TextButton(onClick = { showInvite = false }) { Text("Cancel") } },
        )
    }

    lastIssued?.let { creds ->
        AlertDialog(
            onDismissRequest = { vm.clearLastIssuedInvite() },
            icon = { Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
            title = { Text("Login ID Ready to Share") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Share these one-time credentials with ${creds.fullName}. They can sign in on the \"Teacher / Staff ID\" tab and verify with Google.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Role: ${creds.role.label}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            if (creds.schoolName.isNotBlank()) {
                                Text("School: ${creds.schoolName}", style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("ADMIN-ISSUED ID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(creds.employeeId, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("INVITE / ACCESS CODE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(creds.inviteCode, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                copyText(context, "Robo Vance Invite", "ID: ${creds.employeeId} | Code: ${creds.inviteCode}")
                                vm.showToast("Copied ID & Invite Code.")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("dialog_copy_invite_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                shareInviteCredentials(
                                    context = context,
                                    fullName = creds.fullName,
                                    roleLabel = creds.role.label,
                                    employeeId = creds.employeeId,
                                    inviteCode = creds.inviteCode,
                                    schoolName = creds.schoolName,
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("dialog_share_invite_button"),
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.clearLastIssuedInvite() }) { Text("Done") }
            },
        )
    }

    editingUser?.let { target ->
        var role by remember(target.id) { mutableStateOf(target.roleType) }
        var active by remember(target.id) { mutableStateOf(target.active) }
        var dept by remember(target.id) { mutableStateOf(target.department) }
        val selectableRoles = if (profile.roleType == UserRoleType.SUPER_ADMIN) {
            listOf(UserRoleType.ADMIN, UserRoleType.MEMBER, UserRoleType.TEACHER)
        } else {
            listOf(UserRoleType.MEMBER, UserRoleType.TEACHER)
        }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("Manage ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Assign Role", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectableRoles.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label.substringBefore(" ")) })
                        }
                    }
                    OutlinedTextField(dept, { dept = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Account Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Updated access for ${target.fullName}") {
                        vm.repository.updateUserRoleAndStatus(target.userId, role, active, dept, target.schoolId, target.schoolName)
                    }
                    editingUser = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("Cancel") } },
        )
    }
}
