package com.example.ui.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.*
import com.example.ui.auth.signOutWorkspace
import com.example.ui.components.*
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty
import java.util.Locale

@Composable
fun NotificationsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val notifications = vm.notifications.collectAsStateWithLifecycle().value.dataOrEmpty()
    val announcements = vm.announcements.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (profile.roleType.isStaffAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Rounded.Campaign, null) },
                    text = { Text("Announce") },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("Announcements") }
            if (announcements.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.Campaign, "No Announcements", "Company-wide announcements and training updates appear here.") }
            }
            items(announcements.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { ann ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ann.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(ann.audience, BadgeTone.BLUE)
                        }
                        Text(ann.message, style = MaterialTheme.typography.bodySmall)
                        if (ann.authorName.isNotBlank()) Text("Posted by ${ann.authorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item { SectionHeader("My Notifications") }
            if (notifications.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.NotificationsNone, "You're All Caught Up", "Task assignments, ticket replies, and alerts appear here.") }
            }
            items(notifications.sortedByDescending { it.createdAt?.seconds ?: 0L }, key = { it.id }) { n ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!n.read) {
                            TextButton(onClick = { vm.perform("Marked as read") { vm.ops.markNotificationRead(n.id) } }) {
                                Text("Read")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf("ALL") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(message, { message = it }, label = { Text("Message *") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "MEMBERS", "TEACHERS").forEach { aud ->
                            FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Announcement published") { vm.ops.createAnnouncement(title, message, audience, profile) }
                    showCreate = false
                }, enabled = title.trim().length >= 2 && message.trim().length >= 2) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun CalendarEventsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val events = vm.events.collectAsStateWithLifecycle().value.dataOrEmpty()
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (profile.roleType.isStaffAdmin) {
                ExtendedFloatingActionButton(onClick = { showCreate = true }, icon = { Icon(Icons.Rounded.Event, null) }, text = { Text("Add Event") })
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("Company Calendar") }
            if (events.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.CalendarMonth, "No Events Scheduled", "Teacher training, workshops, school visits, and deadlines appear here.") }
            }
            items(events.sortedBy { it.date }, key = { it.id }) { event ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.EventNote, null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text("${event.date} ${if (event.timeLabel.isNotBlank()) "• ${event.timeLabel}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            if (event.location.isNotBlank()) Text(event.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusBadge(event.typeEnum.label, BadgeTone.GREEN)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("2026-12-28") }
        var time by remember { mutableStateOf("10:00 AM") }
        var location by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(EventType.TRAINING) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Calendar Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EventType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(location, { location = it }, label = { Text("Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Event added to calendar") { vm.ops.createEvent(title, type, date, time, location, "", "ALL") }
                    showCreate = false
                }, enabled = title.trim().length >= 2) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun MessagesScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val messages = vm.messages.collectAsStateWithLifecycle().value.dataOrEmpty()
    val users = vm.allUsers.collectAsStateWithLifecycle().value.dataOrEmpty()
    var draft by remember { mutableStateOf("") }
    var activeThreadId by remember { mutableStateOf(GLOBAL_CHAT_THREAD_ID) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    val threads = remember(messages, profile) {
        if (profile.roleType.isStaffAdmin) {
            val directThreads = messages
                .map { it.threadUserId }
                .filter { it.isNotBlank() && it != GLOBAL_CHAT_THREAD_ID }
                .distinct()
            listOf(GLOBAL_CHAT_THREAD_ID) + directThreads
        } else {
            listOf(GLOBAL_CHAT_THREAD_ID, profile.userId)
        }
    }

    val isGlobalActive = activeThreadId == GLOBAL_CHAT_THREAD_ID
    val visibleMessages = remember(messages, activeThreadId) {
        messages
            .filter { it.threadUserId == activeThreadId }
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    LaunchedEffect(visibleMessages.size, activeThreadId) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Channel Switcher (Everyone Chat + Direct Threads)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            threads.forEach { tid ->
                val label = when {
                    tid == GLOBAL_CHAT_THREAD_ID -> "Everyone (All)"
                    !profile.roleType.isStaffAdmin && tid == profile.userId -> "Direct to Admin"
                    else -> users.firstOrNull { it.userId == tid }?.fullName ?: "Direct ${tid.take(6)}"
                }
                val icon = when {
                    tid == GLOBAL_CHAT_THREAD_ID -> Icons.Rounded.Groups
                    else -> Icons.Rounded.Lock
                }
                FilterChip(
                    selected = activeThreadId == tid,
                    onClick = { activeThreadId = tid },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag(
                        if (tid == GLOBAL_CHAT_THREAD_ID) "chat_channel_everyone" else "chat_channel_${tid.take(8)}"
                    ),
                )
            }
        }

        // Context Banner
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isGlobalActive) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                1.dp,
                if (isGlobalActive) MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isGlobalActive) Icons.Rounded.Campaign else Icons.Rounded.SupportAgent,
                    contentDescription = null,
                    tint = if (isGlobalActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isGlobalActive) {
                        "Everyone Chat — messages sent here appear in every Admin, Member, and Teacher account."
                    } else {
                        "Private Thread — visible only to you and Robo Vance Admins."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (visibleMessages.isEmpty()) {
                item {
                    EmptyStateView(
                        Icons.Rounded.Forum,
                        if (isGlobalActive) "Everyone Chat Is Ready" else "Start a Direct Chat",
                        if (isGlobalActive) {
                            "Send a message here to broadcast it to every Robo Vance account in real time."
                        } else {
                            "Send a private message to coordinate directly with Admins."
                        },
                    )
                }
            }
            items(visibleMessages, key = { it.id }) { msg ->
                val isMine = msg.senderId == profile.userId
                val roleLabel = UserRoleType.fromRaw(msg.senderRole).label
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.widthIn(max = 300.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isMine) "You" else msg.senderName.ifBlank { roleLabel },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMine) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isMine) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = roleLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = msg.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = {
                    Text(if (isGlobalActive) "Message everyone…" else "Write a private message…")
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("message_input"),
            )
            IconButton(
                onClick = {
                    val body = draft.trim()
                    if (body.isNotEmpty()) {
                        vm.perform(
                            if (isGlobalActive) "Message sent to everyone" else "Message sent"
                        ) {
                            vm.ops.sendMessage(
                                threadUserId = activeThreadId,
                                recipientId = if (isGlobalActive) GLOBAL_CHAT_THREAD_ID else activeThreadId,
                                body = body,
                                actor = profile,
                            )
                        }
                        draft = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isGlobalActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
                    .testTag("send_message_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}

@Composable
fun ProfileSettingsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val darkMode by vm.darkMode.collectAsStateWithLifecycle()

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showActivateId by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(20.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.robo_vance_logo_clean),
                        contentDescription = "ROBO VANCE logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(54.dp),
                    )
                    Text(profile.fullName, style = MaterialTheme.typography.headlineSmall)
                    StatusBadge("${profile.roleType.label} • ${profile.employeeId}", BadgeTone.BLUE)
                    Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (profile.department.isNotBlank() || profile.schoolName.isNotBlank()) {
                        Text(
                            listOf(profile.department, profile.schoolName).filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Edit Profile", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { vm.perform("Profile updated") { vm.repository.updateMyProfile(fullName, phone) } },
                        enabled = fullName.trim().isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Save Profile Changes") }
                }
            }
        }

        if (profile.roleType != UserRoleType.SUPER_ADMIN) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Activate Admin-Issued ID", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (profile.claimedInviteKey.isBlank()) "Link your Teacher or Staff ID & Invite Code."
                                else "Switch to a newly issued ID & Invite Code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { showActivateId = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("profile_activate_id_button"),
                        ) { Text("Enter ID") }
                    }
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark Slate Theme", style = MaterialTheme.typography.titleSmall)
                        Text("Switch between light corporate & dark mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = darkMode, onCheckedChange = { vm.toggleDarkMode() })
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Firebase Services Note", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Cloud Firestore and Google Sign-In are active. To enable Email/Password sign-in, Firebase Storage file uploads, or FCM push notifications, configure them manually in the Firebase Console.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { showSignOutConfirm = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showActivateId) {
        ActivateIssuedIdDialog(vm = vm, onDismiss = { showActivateId = false })
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("You will be signed out of your Robo Vance workspace on this device.") },
            confirmButton = {
                Button(onClick = {
                    showSignOutConfirm = false
                    signOutWorkspace(credentialManager, scope)
                }) { Text("Sign Out") }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ActivateIssuedIdDialog(
    vm: WorkspaceViewModel,
    onDismiss: () -> Unit,
) {
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    var employeeId by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
        title = { Text("Activate Admin-Issued ID") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the unique ID and Invite Code generated by your Robo Vance Admin to activate your assigned school, department, and role.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = employeeId,
                    onValueChange = {
                        employeeId = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(40)
                        errorText = null
                    },
                    label = { Text("Admin-Issued ID") },
                    placeholder = { Text("e.g. RV-TCH-4821") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_employee_id_input"),
                )
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = {
                        inviteCode = it.uppercase(Locale.US).filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(40)
                        errorText = null
                    },
                    label = { Text("Invite / Access Code") },
                    placeholder = { Text("e.g. INV-593821") },
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.fillMaxWidth().testTag("dialog_invite_code_input"),
                )
                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanId = employeeId.trim().uppercase(Locale.US)
                    val cleanCode = inviteCode.trim().uppercase(Locale.US)
                    when {
                        cleanId.length < 3 -> errorText = "Enter a valid ID (e.g. RV-TCH-4821)."
                        cleanCode.length < 4 -> errorText = "Enter a valid Invite Code (e.g. INV-593821)."
                        else -> vm.claimInvite(cleanId, cleanCode) { ok, msg ->
                            if (ok) onDismiss() else errorText = msg
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("dialog_activate_id_submit"),
            ) {
                Text(if (isBusy) "Verifying…" else "Activate ID")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Cancel") }
        },
    )
}
