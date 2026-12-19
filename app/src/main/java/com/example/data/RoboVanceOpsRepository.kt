package com.example.data

import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class RoboVanceOpsRepository(private val core: RoboVanceRepository) {
    private val db = core.db

    private fun code(prefix: String): String = "$prefix-${Random.nextInt(1000, 9999)}"

    // ---- Schools ----
    suspend fun saveSchool(
        name: String,
        address: String,
        contact: String,
        adminName: String,
        status: SchoolStatus,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("schools", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(name.trim().length in 2..160) { "School name must be at least 2 characters." }
        val schoolCode = code("RV-SCH")
        db.collection("schools").document().set(
            mapOf(
                "schoolCode" to schoolCode,
                "name" to name.trim(),
                "address" to address.trim().take(300),
                "contactDetails" to contact.trim().take(160),
                "adminName" to adminName.trim().take(120),
                "status" to if (actor.roleType.isStaffAdmin) status.name else SchoolStatus.PENDING.name,
                "requestedBy" to uid,
                "assignedTeacherIds" to listOf(uid),
                "assignedMemberIds" to emptyList<String>(),
                "activeClassCount" to 0L,
                "studentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        core.logActivityInternal(uid, actor.fullName, actor.role, "SCHOOL_CREATED", "SCHOOL", "Submitted school $schoolCode ($name)")
    }

    suspend fun updateSchoolStatus(schoolId: String, status: SchoolStatus, actor: UserProfile): Result<Unit> =
        core.safeWrite("schools/$schoolId", OperationType.UPDATE) {
            val uid = core.requireUserId()
            db.collection("schools").document(schoolId).update(
                mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            core.logActivityInternal(uid, actor.fullName, actor.role, "SCHOOL_STATUS", "SCHOOL", "Updated school status to ${status.label}")
        }

    // ---- Classes, Students, Attendance ----
    suspend fun createClass(
        name: String,
        level: Int,
        projectType: String,
        schoolId: String,
        schoolName: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("classes", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(name.trim().length in 2..120) { "Class name must be at least 2 characters." }
        require(level in 3..12) { "Class level must be between 3 and 12." }
        val classCode = "RV-CLS-${level}${Random.nextInt(10, 99)}"
        db.collection("classes").document().set(
            mapOf(
                "classCode" to classCode,
                "name" to name.trim(),
                "level" to level.toLong(),
                "projectType" to projectType.trim().take(120),
                "schoolId" to schoolId.ifBlank { "unassigned" }.take(128),
                "schoolName" to schoolName.trim().take(160),
                "teacherId" to uid,
                "teacherName" to actor.fullName.take(120),
                "archived" to false,
                "studentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        core.logActivityInternal(uid, actor.fullName, actor.role, "CLASS_CREATED", "CLASS", "Created class $classCode ($name)")
    }

    suspend fun toggleClassArchive(classId: String, archived: Boolean): Result<Unit> =
        core.safeWrite("classes/$classId", OperationType.UPDATE) {
            core.requireUserId()
            db.collection("classes").document(classId).update(
                mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun addStudent(
        name: String,
        rollNumber: String,
        cls: RoboticsClass,
        guardianContact: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("students", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(name.trim().isNotEmpty()) { "Student name is required." }
        require(rollNumber.trim().isNotEmpty()) { "Roll number is required." }
        db.collection("students").document().set(
            mapOf(
                "name" to name.trim().take(120),
                "rollNumber" to rollNumber.trim().take(40),
                "classId" to cls.id,
                "className" to cls.name.take(120),
                "schoolId" to cls.schoolId,
                "teacherId" to uid,
                "guardianContact" to guardianContact.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("classes").document(cls.id).update(
            mapOf("studentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun saveAttendance(
        cls: RoboticsClass,
        date: String,
        presentIds: List<String>,
        absentIds: List<String>,
    ): Result<Unit> = core.safeWrite("attendance", OperationType.CREATE) {
        val uid = core.requireUserId()
        val safeId = "${cls.id}_${date}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val docRef = db.collection("attendance").document(safeId)
        val snap = docRef.get().await()
        if (snap.exists()) {
            docRef.update(
                mapOf(
                    "presentCount" to presentIds.size.toLong(),
                    "absentCount" to absentIds.size.toLong(),
                    "presentStudentIds" to presentIds.take(200),
                    "absentStudentIds" to absentIds.take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "classId" to cls.id,
                    "className" to cls.name.take(120),
                    "schoolId" to cls.schoolId,
                    "teacherId" to uid,
                    "date" to date,
                    "presentCount" to presentIds.size.toLong(),
                    "absentCount" to absentIds.size.toLong(),
                    "presentStudentIds" to presentIds.take(200),
                    "absentStudentIds" to absentIds.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    // ---- Curriculum, Projects, Materials ----
    suspend fun addCurriculum(
        classLevel: Int,
        unitNumber: Int,
        unitTitle: String,
        lessonTitle: String,
        description: String,
        objectives: String,
        duration: String,
        hardware: String,
        activities: String,
        projectName: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("curriculum", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(unitTitle.trim().length >= 2 && lessonTitle.trim().length >= 2) { "Unit and lesson titles are required." }
        db.collection("curriculum").document().set(
            mapOf(
                "classLevel" to classLevel.coerceIn(3, 12).toLong(),
                "unitNumber" to unitNumber.coerceIn(1, 50).toLong(),
                "unitTitle" to unitTitle.trim().take(140),
                "lessonTitle" to lessonTitle.trim().take(160),
                "description" to description.trim().take(1000),
                "objectives" to objectives.trim().take(800),
                "duration" to duration.trim().ifBlank { "45 min" }.take(60),
                "coreConcepts" to "",
                "suggestedHardware" to hardware.trim().take(500),
                "practicalActivities" to activities.trim().take(1000),
                "projectName" to projectName.trim().take(140),
                "published" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        core.logActivityInternal(uid, actor.fullName, actor.role, "CURRICULUM_PUBLISHED", "CURRICULUM", "Published Class $classLevel lesson: $lessonTitle")
    }

    suspend fun addProject(
        name: String,
        classLevel: Int,
        difficulty: ProjectDifficulty,
        description: String,
        components: String,
        wiring: String,
        principle: String,
        codeSnippet: String,
        pptUrl: String,
        pdfUrl: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("projects", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(name.trim().length >= 2) { "Project name is required." }
        db.collection("projects").document().set(
            mapOf(
                "name" to name.trim().take(160),
                "classLevel" to classLevel.coerceIn(3, 12).toLong(),
                "difficulty" to difficulty.name,
                "description" to description.trim().take(1000),
                "components" to components.trim().take(800),
                "circuitDiagram" to "",
                "wiringInstructions" to wiring.trim().take(1200),
                "workingPrinciple" to principle.trim().take(1200),
                "programmingCode" to codeSnippet.trim().take(4000),
                "pptUrl" to pptUrl.trim().take(500),
                "pdfUrl" to pdfUrl.trim().take(500),
                "published" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        core.logActivityInternal(uid, actor.fullName, actor.role, "PROJECT_PUBLISHED", "PROJECT", "Published robotics project: $name")
    }

    suspend fun addLearningMaterial(
        title: String,
        type: MaterialType,
        classLevel: Int,
        projectName: String,
        description: String,
        fileUrl: String,
        actor: UserProfile,
        fileSizeLabel: String = "External Link",
    ): Result<Unit> = core.safeWrite("learningMaterials", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(title.trim().length >= 2) { "Material title is required." }
        val safeSizeLabel = fileSizeLabel.trim().ifBlank {
            if (fileUrl.startsWith(LOCAL_MATERIAL_PREFIX)) "Device File" else "External Link"
        }.take(40)
        db.collection("learningMaterials").document().set(
            mapOf(
                "title" to title.trim().take(160),
                "fileType" to type.name,
                "classLevel" to classLevel.coerceIn(3, 12).toLong(),
                "projectName" to projectName.trim().take(140),
                "description" to description.trim().take(800),
                "fileUrl" to fileUrl.trim().take(500),
                "fileSizeLabel" to safeSizeLabel,
                "published" to true,
                "uploadedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        core.logActivityInternal(uid, actor.fullName, actor.role, "MATERIAL_UPLOADED", "MATERIAL", "Published ${type.name}: $title")
    }

    suspend fun deleteLearningMaterial(materialId: String): Result<Unit> =
        core.safeWrite("learningMaterials/$materialId", OperationType.DELETE) {
            core.requireUserId()
            db.collection("learningMaterials").document(materialId).delete().await()
        }

    // ---- Tasks, Visits, Inventory, Expenses, Tickets ----
    suspend fun assignTask(
        title: String,
        description: String,
        assignedToUid: String,
        assignedToName: String,
        schoolId: String,
        schoolName: String,
        deadline: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("tasks", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(title.trim().length >= 2) { "Task title is required." }
        require(assignedToUid.isNotBlank()) { "Select an assignee." }
        db.collection("tasks").document().set(
            mapOf(
                "title" to title.trim().take(160),
                "description" to description.trim().take(1200),
                "assignedTo" to assignedToUid,
                "assignedToName" to assignedToName.take(120),
                "schoolId" to schoolId.take(128),
                "schoolName" to schoolName.take(160),
                "deadline" to deadline.trim().take(40),
                "status" to TaskStatus.PENDING.name,
                "notes" to "",
                "attachmentUri" to "",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        pushNotification(assignedToUid, "New Task Assigned", title.trim(), "TASK")
    }

    suspend fun updateTaskProgress(taskId: String, status: TaskStatus, notes: String, attachmentUri: String): Result<Unit> =
        core.safeWrite("tasks/$taskId", OperationType.UPDATE) {
            core.requireUserId()
            db.collection("tasks").document(taskId).update(
                mapOf(
                    "status" to status.name,
                    "notes" to notes.trim().take(1000),
                    "attachmentUri" to attachmentUri.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun submitSchoolVisit(
        schoolId: String,
        schoolName: String,
        visitDate: String,
        purpose: String,
        notes: String,
        photoUri: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("schoolVisits", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(purpose.trim().length >= 2) { "Visit purpose is required." }
        db.collection("schoolVisits").document().set(
            mapOf(
                "memberId" to uid,
                "memberName" to actor.fullName.take(120),
                "schoolId" to schoolId.ifBlank { "general" }.take(128),
                "schoolName" to schoolName.ifBlank { "School Visit" }.take(160),
                "visitDate" to visitDate.trim().take(20),
                "purpose" to purpose.trim().take(240),
                "notes" to notes.trim().take(1500),
                "photoUri" to photoUri.take(500),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun addInventoryItem(
        name: String,
        category: String,
        quantity: Long,
        condition: String,
        catalogItem: Boolean,
        notes: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("inventory", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(name.trim().length >= 2) { "Item name is required." }
        db.collection("inventory").document().set(
            mapOf(
                "name" to name.trim().take(140),
                "category" to category.trim().ifBlank { "Components" }.take(80),
                "sku" to code("RV-KIT"),
                "quantity" to quantity.coerceIn(0, 100000),
                "minThreshold" to 5L,
                "condition" to if (condition in listOf("GOOD", "LOW_STOCK", "DAMAGED")) condition else "GOOD",
                "schoolId" to actor.schoolId,
                "catalogItem" to catalogItem,
                "requestedBy" to if (catalogItem) "" else uid,
                "requestedByName" to if (catalogItem) "" else actor.fullName.take(120),
                "requestStatus" to if (catalogItem) "NONE" else "PENDING",
                "notes" to notes.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun reviewInventoryRequest(itemId: String, status: ApprovalStatus): Result<Unit> =
        core.safeWrite("inventory/$itemId", OperationType.UPDATE) {
            core.requireUserId()
            db.collection("inventory").document(itemId).update(
                mapOf("requestStatus" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun submitExpense(
        amount: Double,
        category: String,
        description: String,
        receiptUri: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("expenses", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(amount > 0.0 && amount <= 1_000_000.0) { "Enter a valid expense amount." }
        db.collection("expenses").document().set(
            mapOf(
                "memberId" to uid,
                "memberName" to actor.fullName.take(120),
                "amount" to amount,
                "category" to category.trim().ifBlank { "Travel" }.take(80),
                "description" to description.trim().take(600),
                "receiptUri" to receiptUri.take(500),
                "status" to ApprovalStatus.PENDING.name,
                "reviewedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun reviewExpense(expenseId: String, status: ApprovalStatus): Result<Unit> =
        core.safeWrite("expenses/$expenseId", OperationType.UPDATE) {
            val uid = core.requireUserId()
            db.collection("expenses").document(expenseId).update(
                mapOf("status" to status.name, "reviewedBy" to uid, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun createSupportTicket(
        category: TicketCategory,
        subject: String,
        description: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("supportTickets", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(subject.trim().length >= 2) { "Subject is required." }
        db.collection("supportTickets").document().set(
            mapOf(
                "teacherId" to uid,
                "teacherName" to actor.fullName.take(120),
                "schoolId" to actor.schoolId,
                "schoolName" to actor.schoolName.ifBlank { "Partner School" }.take(160),
                "category" to category.name,
                "subject" to subject.trim().take(160),
                "description" to description.trim().take(1500),
                "status" to TicketStatus.OPEN.name,
                "adminReply" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun updateTicket(ticketId: String, status: TicketStatus, reply: String, teacherId: String): Result<Unit> =
        core.safeWrite("supportTickets/$ticketId", OperationType.UPDATE) {
            core.requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to reply.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (teacherId.isNotBlank()) {
                pushNotification(teacherId, "Support Ticket ${status.label}", reply.ifBlank { "Your ticket status was updated." }, "SUPPORT")
            }
        }

    // ---- Announcements, Events, Notifications, Messages ----
    suspend fun createAnnouncement(title: String, message: String, audience: String, actor: UserProfile): Result<Unit> =
        core.safeWrite("announcements", OperationType.CREATE) {
            val uid = core.requireUserId()
            require(title.trim().length >= 2 && message.trim().length >= 2) { "Title and message are required." }
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim().take(160),
                    "message" to message.trim().take(2000),
                    "audience" to audience,
                    "schoolId" to "",
                    "authorName" to actor.fullName.take(120),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun createEvent(
        title: String,
        type: EventType,
        date: String,
        timeLabel: String,
        location: String,
        description: String,
        visibility: String,
    ): Result<Unit> = core.safeWrite("events", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(title.trim().length >= 2) { "Event title is required." }
        db.collection("events").document().set(
            mapOf(
                "title" to title.trim().take(160),
                "eventType" to type.name,
                "date" to date.trim().take(20),
                "timeLabel" to timeLabel.trim().take(40),
                "location" to location.trim().take(160),
                "description" to description.trim().take(800),
                "visibility" to visibility,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun sendMessage(
        threadUserId: String,
        recipientId: String,
        body: String,
        actor: UserProfile,
    ): Result<Unit> = core.safeWrite("messages", OperationType.CREATE) {
        val uid = core.requireUserId()
        require(body.trim().isNotEmpty()) { "Message cannot be empty." }
        val isGlobal = threadUserId == GLOBAL_CHAT_THREAD_ID
        val participants = if (isGlobal) {
            listOf(GLOBAL_CHAT_THREAD_ID, uid).distinct()
        } else {
            listOf(threadUserId, uid, recipientId).filter { it.isNotBlank() }.distinct().take(5)
        }
        val finalRecipient = if (isGlobal) GLOBAL_CHAT_THREAD_ID else recipientId
        db.collection("messages").document().set(
            mapOf(
                "threadUserId" to threadUserId,
                "senderId" to uid,
                "senderName" to actor.fullName.take(120),
                "senderRole" to actor.role,
                "recipientId" to finalRecipient,
                "participants" to participants,
                "body" to body.trim().take(1500),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        core.safeWrite("notifications/$notificationId", OperationType.UPDATE) {
            core.requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    private suspend fun pushNotification(userId: String, title: String, body: String, type: String) {
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "userId" to userId,
                    "title" to title.take(160),
                    "body" to body.take(600),
                    "type" to type.take(60),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (_: Exception) {
            // Best effort internal notification
        }
    }
}
