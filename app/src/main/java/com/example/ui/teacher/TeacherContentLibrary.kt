package com.example.ui.teacher

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.WorkspaceViewModel
import com.example.viewmodel.dataOrEmpty
import kotlinx.coroutines.launch

@Composable
fun CurriculumLibraryScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val itemsList = vm.curriculum.collectAsStateWithLifecycle().value.dataOrEmpty()
    var selectedLevel by remember { mutableStateOf<Int?>(null) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(itemsList, selectedLevel) {
        itemsList.filter { selectedLevel == null || it.classLevel.toInt() == selectedLevel }
            .sortedWith(compareBy({ it.classLevel }, { it.unitNumber }))
    }

    Scaffold(
        floatingActionButton = {
            if (profile.roleType.isStaffAdmin) {
                ExtendedFloatingActionButton(onClick = { showCreate = true }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Publish Unit") })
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
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedLevel == null, onClick = { selectedLevel = null }, label = { Text("All (3–12)") })
                    (3..12).forEach { lvl ->
                        FilterChip(selected = selectedLevel == lvl, onClick = { selectedLevel = lvl }, label = { Text("Class $lvl") })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.MenuBook, "No Curriculum Units", "Published Class 3–12 robotics lessons appear here automatically.") }
            }
            items(filtered, key = { it.id }) { item ->
                val expanded = expandedId == item.id
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { expandedId = if (expanded) null else item.id },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge("Class ${item.classLevel} • Unit ${item.unitNumber}", BadgeTone.BLUE)
                            Text(item.duration.ifBlank { "45 min" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(item.lessonTitle, style = MaterialTheme.typography.titleMedium)
                        if (item.description.isNotBlank()) Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                if (item.objectives.isNotBlank()) DetailLine("Objectives", item.objectives)
                                if (item.suggestedHardware.isNotBlank()) DetailLine("Hardware", item.suggestedHardware)
                                if (item.practicalActivities.isNotBlank()) DetailLine("Activities", item.practicalActivities)
                                if (item.projectName.isNotBlank()) DetailLine("Project", item.projectName)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var lvl by remember { mutableStateOf("6") }
        var unitNo by remember { mutableStateOf("1") }
        var unitTitle by remember { mutableStateOf("") }
        var lessonTitle by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var hardware by remember { mutableStateOf("") }
        var activities by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Publish Curriculum Lesson") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(lvl, { lvl = it.filter(Char::isDigit) }, label = { Text("Class (3-12)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(unitNo, { unitNo = it.filter(Char::isDigit) }, label = { Text("Unit #") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(unitTitle, { unitTitle = it }, label = { Text("Unit Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(lessonTitle, { lessonTitle = it }, label = { Text("Lesson Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(hardware, { hardware = it }, label = { Text("Suggested Hardware") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(activities, { activities = it }, label = { Text("Practical Activities") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.perform("Curriculum lesson published") {
                        vm.ops.addCurriculum(lvl.toIntOrNull() ?: 6, unitNo.toIntOrNull() ?: 1, unitTitle, lessonTitle, desc, "", "45 min", hardware, activities, "", profile)
                    }
                    showCreate = false
                }, enabled = unitTitle.trim().length >= 2 && lessonTitle.trim().length >= 2) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun RoboticsProjectsScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val context = LocalContext.current
    val projects = vm.projects.collectAsStateWithLifecycle().value.dataOrEmpty()
    var filterDiff by remember { mutableStateOf<ProjectDifficulty?>(null) }
    var selectedProject by remember { mutableStateOf<RoboticsProject?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = projects.filter { filterDiff == null || it.difficultyType == filterDiff }

    Scaffold(
        floatingActionButton = {
            if (profile.roleType.isStaffAdmin) {
                ExtendedFloatingActionButton(onClick = { showCreate = true }, icon = { Icon(Icons.Rounded.Add, null) }, text = { Text("Add Project") })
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = filterDiff == null, onClick = { filterDiff = null }, label = { Text("All") })
                    ProjectDifficulty.entries.forEach { d ->
                        FilterChip(selected = filterDiff == d, onClick = { filterDiff = d }, label = { Text(d.label) })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyStateView(Icons.Rounded.PrecisionManufacturing, "No Robotics Projects", "Projects include components, wiring steps, working principle, and code.") }
            }
            items(filtered, key = { it.id }) { proj ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedProject = proj },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge("Class ${proj.classLevel}", BadgeTone.BLUE)
                            StatusBadge(proj.difficultyType.label, BadgeTone.GREEN)
                        }
                        Text(proj.name, style = MaterialTheme.typography.titleMedium)
                        if (proj.description.isNotBlank()) Text(proj.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tap for components, wiring & programming code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    selectedProject?.let { proj ->
        AlertDialog(
            onDismissRequest = { selectedProject = null },
            title = { Text(proj.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailLine("Class / Level", "Class ${proj.classLevel} • ${proj.difficultyType.label}")
                    if (proj.components.isNotBlank()) DetailLine("Components", proj.components)
                    if (proj.wiringInstructions.isNotBlank()) DetailLine("Wiring", proj.wiringInstructions)
                    if (proj.workingPrinciple.isNotBlank()) DetailLine("Working Principle", proj.workingPrinciple)
                    if (proj.programmingCode.isNotBlank()) {
                        Text("Programming Code", style = MaterialTheme.typography.labelLarge)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(10.dp),
                        ) {
                            Text(proj.programmingCode, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (proj.pptUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val temp = LearningMaterial(title = "${proj.name} PPT", fileType = MaterialType.PPTX.name, fileUrl = proj.pptUrl)
                                    DeviceFileHelper.openMaterial(context, temp)?.let { vm.showToast(it) }
                                },
                                modifier = Modifier.testTag("project_open_ppt_button"),
                            ) {
                                Icon(Icons.Rounded.Slideshow, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open PPT")
                            }
                        }
                        if (proj.pdfUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val temp = LearningMaterial(title = "${proj.name} PDF", fileType = MaterialType.PDF.name, fileUrl = proj.pdfUrl)
                                    DeviceFileHelper.openMaterial(context, temp)?.let { vm.showToast(it) }
                                },
                                modifier = Modifier.testTag("project_open_pdf_button"),
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open PDF")
                            }
                        }
                    }
                }
            },
            confirmButton = { Button(onClick = { selectedProject = null }) { Text("Close") } },
        )
    }

    if (showCreate) {
        val scope = rememberCoroutineScope()
        var name by remember { mutableStateOf("") }
        var lvl by remember { mutableStateOf("6") }
        var desc by remember { mutableStateOf("") }
        var components by remember { mutableStateOf("") }
        var wiring by remember { mutableStateOf("") }
        var principle by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var diff by remember { mutableStateOf(ProjectDifficulty.BEGINNER) }
        var pickedPpt by remember { mutableStateOf<PickedDeviceFile?>(null) }
        var isSaving by remember { mutableStateOf(false) }
        var pickError by remember { mutableStateOf<String?>(null) }

        val projectPptLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                val inspected = DeviceFileHelper.inspectUri(context, uri)
                if (inspected != null) {
                    pickedPpt = inspected
                    pickError = null
                } else {
                    pickError = "Could not read selected file."
                }
            }
        }

        AlertDialog(
            onDismissRequest = { if (!isSaving) showCreate = false },
            title = { Text("Publish Robotics Project") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(name, { name = it }, label = { Text("Project Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(lvl, { lvl = it.filter(Char::isDigit) }, label = { Text("Class (3–12)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProjectDifficulty.entries.forEach { d ->
                            FilterChip(selected = diff == d, onClick = { diff = d }, label = { Text(d.label.take(5)) })
                        }
                    }
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(components, { components = it }, label = { Text("Components Required") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(wiring, { wiring = it }, label = { Text("Wiring Instructions") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(principle, { principle = it }, label = { Text("Working Principle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(code, { code = it }, label = { Text("Arduino / ESP32 Code") }, modifier = Modifier.fillMaxWidth())

                    OutlinedButton(
                        onClick = { projectPptLauncher.launch(MATERIAL_PICKER_MIME_TYPES) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("project_pick_ppt_button"),
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(pickedPpt?.displayName ?: "Attach PPT / PDF from Device", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (pickError != null) {
                        Text(pickError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            var savedPptUrl = ""
                            val fileToCopy = pickedPpt
                            if (fileToCopy != null) {
                                val copied = DeviceFileHelper.copyIntoAppStorage(context, fileToCopy)
                                if (copied.isFailure) {
                                    pickError = copied.exceptionOrNull()?.message ?: "Could not save file from device."
                                    isSaving = false
                                    return@launch
                                }
                                savedPptUrl = copied.getOrNull()?.first.orEmpty()
                            }
                            vm.perform("Project published") {
                                vm.ops.addProject(name, lvl.toIntOrNull() ?: 6, diff, desc, components, wiring, principle, code, savedPptUrl, "", profile)
                            }
                            isSaving = false
                            showCreate = false
                        }
                    },
                    enabled = name.trim().length >= 2 && !isSaving,
                ) { Text(if (isSaving) "Saving…" else "Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }, enabled = !isSaving) { Text("Cancel") } },
        )
    }
}

private enum class MaterialSourceTab(val label: String) {
    DEVICE_FILE("Device File"),
    HTTPS_LINK("HTTPS Link"),
}

@Composable
fun MaterialsLibraryScreen(profile: UserProfile, vm: WorkspaceViewModel) {
    val context = LocalContext.current
    val materials = vm.materials.collectAsStateWithLifecycle().value.dataOrEmpty()
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<MaterialType?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<LearningMaterial?>(null) }

    val filtered = materials
        .filter {
            (typeFilter == null || it.materialType == typeFilter) &&
                (query.isBlank() || it.title.contains(query, true) || it.projectName.contains(query, true))
        }
        .sortedByDescending { it.createdAt?.seconds ?: 0L }

    Scaffold(
        floatingActionButton = {
            if (profile.roleType.isStaffAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    icon = { Icon(Icons.Rounded.UploadFile, null) },
                    text = { Text("Upload PPT / File") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_material_fab"),
                )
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
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    placeholder = { Text("Search PPT, PDF, worksheets…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("materials_search_input"),
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = typeFilter == null, onClick = { typeFilter = null }, label = { Text("All") })
                    listOf(MaterialType.PPT, MaterialType.PPTX, MaterialType.PDF, MaterialType.DOCX, MaterialType.WORKSHEET, MaterialType.IMAGE).forEach { t ->
                        FilterChip(selected = typeFilter == t, onClick = { typeFilter = t }, label = { Text(t.label) })
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Slideshow,
                        title = "Library Is Empty",
                        message = if (profile.roleType.isStaffAdmin) {
                            "Tap Upload PPT / File to choose a presentation or PDF directly from your device."
                        } else {
                            "Published PPT, PDF, DOC, and worksheet resources appear here."
                        },
                        actionLabel = if (profile.roleType.isStaffAdmin) "Upload PPT / File" else null,
                        onAction = if (profile.roleType.isStaffAdmin) ({ showCreate = true }) else null,
                    )
                }
            }
            items(filtered, key = { it.id }) { mat ->
                val isLocalFile = mat.fileUrl.startsWith(LOCAL_MATERIAL_PREFIX)
                val hasLocalCopy = remember(mat.fileUrl) {
                    isLocalFile && DeviceFileHelper.resolveLocalFile(context, mat.fileUrl) != null
                }
                val isWebLink = mat.fileUrl.startsWith("https://") || mat.fileUrl.startsWith("http://")
                val matIcon = when (mat.materialType) {
                    MaterialType.PPT, MaterialType.PPTX -> Icons.Rounded.Slideshow
                    MaterialType.PDF -> Icons.Rounded.PictureAsPdf
                    MaterialType.IMAGE -> Icons.Rounded.Image
                    else -> Icons.Rounded.Description
                }
                val iconTint = when (mat.materialType) {
                    MaterialType.PPT, MaterialType.PPTX -> MaterialTheme.colorScheme.primary
                    MaterialType.PDF -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.primary
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(iconTint.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(matIcon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(mat.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    listOf(
                                        mat.materialType.label,
                                        "Class ${mat.classLevel}",
                                        mat.projectName,
                                    ).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(
                                text = when {
                                    isLocalFile && hasLocalCopy -> mat.fileSizeLabel.ifBlank { "Device File" }
                                    isLocalFile -> "Other Device"
                                    isWebLink -> "Cloud Link"
                                    else -> "Metadata"
                                },
                                tone = when {
                                    isLocalFile && hasLocalCopy -> BadgeTone.GREEN
                                    isLocalFile -> BadgeTone.AMBER
                                    isWebLink -> BadgeTone.BLUE
                                    else -> BadgeTone.NEUTRAL
                                },
                            )
                        }

                        if (mat.description.isNotBlank()) {
                            Text(
                                mat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (isLocalFile && !hasLocalCopy) {
                            Text(
                                "Stored locally on the uploader's device. Ask your Admin to share it or attach a cloud HTTPS link.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasLocalCopy || isWebLink) {
                                Button(
                                    onClick = {
                                        DeviceFileHelper.openMaterial(context, mat)?.let { vm.showToast(it) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("open_material_${mat.id}"),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        DeviceFileHelper.shareMaterial(context, mat)?.let { vm.showToast(it) }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("share_material_${mat.id}"),
                                ) {
                                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share", maxLines = 1)
                                }
                            }
                            if (profile.roleType.isStaffAdmin) {
                                IconButton(
                                    onClick = { confirmDelete = mat },
                                    modifier = Modifier.testTag("delete_material_${mat.id}"),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete material", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete Material?") },
            text = { Text("Remove \"${target.title}\" from the library?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        if (target.fileUrl.startsWith(LOCAL_MATERIAL_PREFIX)) {
                            DeviceFileHelper.deleteLocalFileQuietly(context, target.fileUrl)
                        }
                        vm.perform("Material removed") {
                            vm.ops.deleteLearningMaterial(target.id)
                        }
                        confirmDelete = null
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    if (showCreate) {
        UploadMaterialDialog(
            profile = profile,
            vm = vm,
            onDismiss = { showCreate = false },
        )
    }
}

@Composable
private fun UploadMaterialDialog(
    profile: UserProfile,
    vm: WorkspaceViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceTab by remember { mutableStateOf(MaterialSourceTab.DEVICE_FILE) }
    var pickedFile by remember { mutableStateOf<PickedDeviceFile?>(null) }
    var title by remember { mutableStateOf("") }
    var lvl by remember { mutableStateOf("6") }
    var proj by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(MaterialType.PPTX) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val inspected = DeviceFileHelper.inspectUri(context, uri)
            if (inspected != null) {
                pickedFile = inspected
                type = inspected.detectedType
                if (title.isBlank()) {
                    title = inspected.displayName
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .replace('-', ' ')
                        .trim()
                        .take(160)
                }
                errorText = null
            } else {
                errorText = "Unable to read the selected file from device storage."
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Upload PPT / Material") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Source switcher: Device File vs HTTPS Link
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MaterialSourceTab.entries.forEach { tab ->
                            val selected = sourceTab == tab
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable(enabled = !isSaving) {
                                        sourceTab = tab
                                        errorText = null
                                    }
                                    .testTag("material_source_${tab.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (sourceTab == MaterialSourceTab.DEVICE_FILE) {
                    Button(
                        onClick = { filePickerLauncher.launch(MATERIAL_PICKER_MIME_TYPES) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("pick_device_ppt_button"),
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (pickedFile == null) "Choose PPT / File from Device" else "Change Selected File")
                    }

                    pickedFile?.let { file ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (file.detectedType == MaterialType.PPT || file.detectedType == MaterialType.PPTX) {
                                        Icons.Rounded.Slideshow
                                    } else {
                                        Icons.Rounded.Description
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        file.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${file.detectedType.label} • ${file.sizeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { pickedFile = null },
                                    enabled = !isSaving,
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear selected file")
                                }
                            }
                        }
                    }

                    Text(
                        "Files (max 50 MB) are copied securely into app storage and published to the library. To sync the file binary across other devices automatically, use Share or enable Firebase Storage in the Firebase Console.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it; errorText = null },
                        label = { Text("HTTPS Link (Drive / Cloud / Storage)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("material_url_input"),
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorText = null },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("material_title_input"),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MaterialType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(
                    value = lvl,
                    onValueChange = { lvl = it.filter(Char::isDigit).take(2) },
                    label = { Text("Class (3–12)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = proj,
                    onValueChange = { proj = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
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
                    val cleanTitle = title.trim()
                    if (cleanTitle.length < 2) {
                        errorText = "Enter a title (at least 2 characters)."
                        return@Button
                    }
                    if (sourceTab == MaterialSourceTab.DEVICE_FILE) {
                        val selected = pickedFile
                        if (selected == null) {
                            errorText = "Choose a PPT or document file from your device first."
                            return@Button
                        }
                        scope.launch {
                            isSaving = true
                            errorText = null
                            val copyResult = DeviceFileHelper.copyIntoAppStorage(context, selected)
                            copyResult.onSuccess { (localRef, sizeLabel) ->
                                vm.perform("Uploaded ${type.label}: $cleanTitle") {
                                    vm.ops.addLearningMaterial(
                                        title = cleanTitle,
                                        type = type,
                                        classLevel = (lvl.toIntOrNull() ?: 6).coerceIn(3, 12),
                                        projectName = proj,
                                        description = desc,
                                        fileUrl = localRef,
                                        actor = profile,
                                        fileSizeLabel = sizeLabel,
                                    )
                                }
                                isSaving = false
                                onDismiss()
                            }.onFailure { err ->
                                errorText = err.message ?: "Failed to read the selected device file."
                                isSaving = false
                            }
                        }
                    } else {
                        val cleanUrl = url.trim()
                        if (cleanUrl.isNotBlank() && !cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
                            errorText = "Enter a valid https:// or http:// link."
                            return@Button
                        }
                        vm.perform("Material published for teachers") {
                            vm.ops.addLearningMaterial(
                                title = cleanTitle,
                                type = type,
                                classLevel = (lvl.toIntOrNull() ?: 6).coerceIn(3, 12),
                                projectName = proj,
                                description = desc,
                                fileUrl = cleanUrl,
                                actor = profile,
                                fileSizeLabel = "External Link",
                            )
                        }
                        onDismiss()
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("publish_material_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving…")
                } else {
                    Text(if (sourceTab == MaterialSourceTab.DEVICE_FILE) "Upload & Publish" else "Publish")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
        },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}
