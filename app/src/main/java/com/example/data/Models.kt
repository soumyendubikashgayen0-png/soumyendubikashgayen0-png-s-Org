package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_SUPER_ADMIN_EMAIL = "soumyendubikashgayen0@gmail.com"
const val GLOBAL_CHAT_THREAD_ID = "ALL"

enum class UserRoleType(val label: String, val prefix: String) {
    SUPER_ADMIN("Super Admin", "RV-SUP"),
    ADMIN("Admin", "RV-ADM"),
    MEMBER("Company Member", "RV-MEM"),
    TEACHER("Teacher", "RV-TCH");

    val isStaffAdmin: Boolean get() = this == SUPER_ADMIN || this == ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRoleType =
            entries.firstOrNull { it.name == raw } ?: TEACHER
    }
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    OVERDUE("Overdue");

    companion object {
        fun fromRaw(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ApprovalStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class SchoolStatus(val label: String) {
    PENDING("Pending Approval"),
    ACTIVE("Active"),
    INACTIVE("Inactive");

    companion object {
        fun fromRaw(raw: String?): SchoolStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TicketStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ProjectDifficulty(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromRaw(raw: String?): ProjectDifficulty =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class MaterialType(val label: String) {
    PPT("PPT"),
    PPTX("PPTX"),
    PDF("PDF"),
    DOC("DOC"),
    DOCX("DOCX"),
    IMAGE("Image"),
    WORKSHEET("Worksheet");

    companion object {
        fun fromRaw(raw: String?): MaterialType =
            entries.firstOrNull { it.name == raw } ?: PDF
    }
}

enum class EventType(val label: String) {
    TRAINING("Teacher Training"),
    WORKSHOP("Workshop"),
    VISIT("School Visit"),
    MEETING("Meeting"),
    COMPETITION("Competition"),
    HOLIDAY("Holiday"),
    DEADLINE("Deadline");

    companion object {
        fun fromRaw(raw: String?): EventType =
            entries.firstOrNull { it.name == raw } ?: MEETING
    }
}

enum class TicketCategory(val label: String) {
    DAMAGED_KIT("Damaged Kit"),
    MISSING_PART("Missing Part"),
    TECHNICAL("Technical"),
    GENERAL("General");

    companion object {
        fun fromRaw(raw: String?): TicketCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRoleType.TEACHER.name,
    val department: String = "",
    val responsibilities: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val photoUrl: String = "",
    val active: Boolean = true,
    val mustChangePassword: Boolean = false,
    val claimedInviteKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleType: UserRoleType get() = UserRoleType.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class AccountInvite(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRoleType.TEACHER.name,
    val department: String = "",
    val responsibilities: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val status: String = "PENDING",
    val inviteCode: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleType: UserRoleType get() = UserRoleType.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class InviteClaim(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val inviteCode: String = "",
    val inviteId: String = "",
    val fullName: String = "",
    val role: String = UserRoleType.TEACHER.name,
    val department: String = "",
    val responsibilities: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val status: String = "PENDING",
    val claimedBy: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleType: UserRoleType get() = UserRoleType.fromRaw(role)
}

data class PendingInviteClaim(
    val employeeId: String,
    val inviteCode: String,
)

data class IssuedInviteCredentials(
    val employeeId: String,
    val inviteCode: String,
    val fullName: String,
    val role: UserRoleType,
    val schoolName: String,
)

@Keep
@IgnoreExtraProperties
data class School(
    @DocumentId val id: String = "",
    val schoolCode: String = "",
    val name: String = "",
    val address: String = "",
    val contactDetails: String = "",
    val adminName: String = "",
    val status: String = SchoolStatus.PENDING.name,
    val requestedBy: String = "",
    val assignedTeacherIds: List<String> = emptyList(),
    val assignedMemberIds: List<String> = emptyList(),
    val activeClassCount: Long = 0L,
    val studentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusType: SchoolStatus get() = SchoolStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class RoboticsClass(
    @DocumentId val id: String = "",
    val classCode: String = "",
    val name: String = "",
    val level: Long = 3L,
    val projectType: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val archived: Boolean = false,
    val studentCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val name: String = "",
    val rollNumber: String = "",
    val classId: String = "",
    val className: String = "",
    val schoolId: String = "",
    val teacherId: String = "",
    val guardianContact: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val classId: String = "",
    val className: String = "",
    val schoolId: String = "",
    val teacherId: String = "",
    val date: String = "",
    val presentCount: Long = 0L,
    val absentCount: Long = 0L,
    val presentStudentIds: List<String> = emptyList(),
    val absentStudentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CurriculumItem(
    @DocumentId val id: String = "",
    val classLevel: Long = 3L,
    val unitNumber: Long = 1L,
    val unitTitle: String = "",
    val lessonTitle: String = "",
    val description: String = "",
    val objectives: String = "",
    val duration: String = "45 min",
    val coreConcepts: String = "",
    val suggestedHardware: String = "",
    val practicalActivities: String = "",
    val projectName: String = "",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoboticsProject(
    @DocumentId val id: String = "",
    val name: String = "",
    val classLevel: Long = 3L,
    val difficulty: String = ProjectDifficulty.BEGINNER.name,
    val description: String = "",
    val components: String = "",
    val circuitDiagram: String = "",
    val wiringInstructions: String = "",
    val workingPrinciple: String = "",
    val programmingCode: String = "",
    val pptUrl: String = "",
    val pdfUrl: String = "",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val difficultyType: ProjectDifficulty get() = ProjectDifficulty.fromRaw(difficulty)
}

@Keep
@IgnoreExtraProperties
data class LearningMaterial(
    @DocumentId val id: String = "",
    val title: String = "",
    val fileType: String = MaterialType.PDF.name,
    val classLevel: Long = 3L,
    val projectName: String = "",
    val description: String = "",
    val fileUrl: String = "",
    val fileSizeLabel: String = "",
    val published: Boolean = true,
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val materialType: MaterialType get() = MaterialType.fromRaw(fileType)
}

@Keep
@IgnoreExtraProperties
data class StaffTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val assignedTo: String = "",
    val assignedToName: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val deadline: String = "",
    val status: String = TaskStatus.PENDING.name,
    val notes: String = "",
    val attachmentUri: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusType: TaskStatus get() = TaskStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SchoolVisit(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val visitDate: String = "",
    val purpose: String = "",
    val notes: String = "",
    val photoUri: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val sku: String = "",
    val quantity: Long = 0L,
    val minThreshold: Long = 5L,
    val condition: String = "GOOD",
    val schoolId: String = "",
    val catalogItem: Boolean = true,
    val requestedBy: String = "",
    val requestedByName: String = "",
    val requestStatus: String = "NONE",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExpenseClaim(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val amount: Double = 0.0,
    val category: String = "Travel",
    val description: String = "",
    val receiptUri: String = "",
    val status: String = ApprovalStatus.PENDING.name,
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusType: ApprovalStatus get() = ApprovalStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val category: String = TicketCategory.TECHNICAL.name,
    val subject: String = "",
    val description: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val statusType: TicketStatus get() = TicketStatus.fromRaw(status)
    val categoryType: TicketCategory get() = TicketCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val audience: String = "ALL",
    val schoolId: String = "",
    val authorName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "GENERAL",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CompanyEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val eventType: String = EventType.TRAINING.name,
    val date: String = "",
    val timeLabel: String = "",
    val location: String = "",
    val description: String = "",
    val visibility: String = "ALL",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val typeEnum: EventType get() = EventType.fromRaw(eventType)
}

@Keep
@IgnoreExtraProperties
data class WorkspaceMessage(
    @DocumentId val id: String = "",
    val threadUserId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "",
    val recipientId: String = "",
    val participants: List<String> = emptyList(),
    val body: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetType: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
