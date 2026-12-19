package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.random.Random

class RoboVanceRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun generateCode(prefix: String): String =
        "$prefix-${Random.nextInt(1000, 9999)}"

    // ---- Real-time Observations (with ESTIMATE for pending server timestamps) ----

    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots().map { snap ->
            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { it.toObjectsSafe() }

    fun observeInvites(): Flow<List<AccountInvite>> =
        db.collection("invitations").snapshots().map { it.toObjectsSafe() }

    fun observeInviteClaims(): Flow<List<InviteClaim>> =
        db.collection("inviteClaims").snapshots().map { it.toObjectsSafe() }

    fun observeSchools(isAdmin: Boolean, uid: String): Flow<List<School>> {
        val query: Query = if (isAdmin) {
            db.collection("schools")
        } else {
            db.collection("schools").whereEqualTo("status", SchoolStatus.ACTIVE.name)
        }
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeMyRequestedSchools(uid: String): Flow<List<School>> =
        db.collection("schools").whereEqualTo("requestedBy", uid).snapshots().map { it.toObjectsSafe() }

    fun observeClasses(isAdmin: Boolean, uid: String): Flow<List<RoboticsClass>> {
        val query: Query = if (isAdmin) db.collection("classes")
        else db.collection("classes").whereEqualTo("teacherId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeStudents(isAdmin: Boolean, uid: String): Flow<List<Student>> {
        val query: Query = if (isAdmin) db.collection("students")
        else db.collection("students").whereEqualTo("teacherId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeAttendance(isAdmin: Boolean, uid: String): Flow<List<AttendanceRecord>> {
        val query: Query = if (isAdmin) db.collection("attendance")
        else db.collection("attendance").whereEqualTo("teacherId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeCurriculum(isAdmin: Boolean): Flow<List<CurriculumItem>> {
        val query: Query = if (isAdmin) db.collection("curriculum")
        else db.collection("curriculum").whereEqualTo("published", true)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeProjects(isAdmin: Boolean): Flow<List<RoboticsProject>> {
        val query: Query = if (isAdmin) db.collection("projects")
        else db.collection("projects").whereEqualTo("published", true)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeMaterials(isAdmin: Boolean): Flow<List<LearningMaterial>> {
        val query: Query = if (isAdmin) db.collection("learningMaterials")
        else db.collection("learningMaterials").whereEqualTo("published", true)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeTasks(isAdmin: Boolean, uid: String): Flow<List<StaffTask>> {
        val query: Query = if (isAdmin) db.collection("tasks")
        else db.collection("tasks").whereEqualTo("assignedTo", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeVisits(isAdmin: Boolean, uid: String): Flow<List<SchoolVisit>> {
        val query: Query = if (isAdmin) db.collection("schoolVisits")
        else db.collection("schoolVisits").whereEqualTo("memberId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeInventoryCatalog(isAdmin: Boolean): Flow<List<InventoryItem>> {
        val query: Query = if (isAdmin) db.collection("inventory")
        else db.collection("inventory").whereEqualTo("catalogItem", true)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeMyInventoryRequests(uid: String): Flow<List<InventoryItem>> =
        db.collection("inventory").whereEqualTo("requestedBy", uid).snapshots().map { it.toObjectsSafe() }

    fun observeExpenses(isAdmin: Boolean, uid: String): Flow<List<ExpenseClaim>> {
        val query: Query = if (isAdmin) db.collection("expenses")
        else db.collection("expenses").whereEqualTo("memberId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeTickets(isAdmin: Boolean, uid: String): Flow<List<SupportTicket>> {
        val query: Query = if (isAdmin) db.collection("supportTickets")
        else db.collection("supportTickets").whereEqualTo("teacherId", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeAnnouncements(isAdmin: Boolean): Flow<List<Announcement>> {
        val query: Query = if (isAdmin) db.collection("announcements")
        else db.collection("announcements").whereEqualTo("audience", "ALL")
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications").whereEqualTo("userId", uid).snapshots().map { it.toObjectsSafe() }

    fun observeEvents(isAdmin: Boolean): Flow<List<CompanyEvent>> {
        val query: Query = if (isAdmin) db.collection("events")
        else db.collection("events").whereEqualTo("visibility", "ALL")
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeMessages(isAdmin: Boolean, uid: String): Flow<List<WorkspaceMessage>> {
        val query: Query = if (isAdmin) db.collection("messages")
        else db.collection("messages").whereArrayContains("participants", uid)
        return query.snapshots().map { it.toObjectsSafe() }
    }

    fun observeGlobalMessages(): Flow<List<WorkspaceMessage>> =
        db.collection("messages")
            .whereEqualTo("threadUserId", GLOBAL_CHAT_THREAD_ID)
            .snapshots()
            .map { it.toObjectsSafe() }

    fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.collection("activityLogs").snapshots().map { it.toObjectsSafe() }

    private inline fun <reified T> com.google.firebase.firestore.QuerySnapshot.toObjectsSafe(): List<T> =
        toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

    // ---- Auth Profile Bootstrap ----

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val roleRef = db.collection("roles").document(uid)
        return try {
            val snap = userRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val email = user.email.orEmpty().lowercase(Locale.US)
            val isOwner = email == BOOTSTRAPPED_SUPER_ADMIN_EMAIL.lowercase(Locale.US) && user.isEmailVerified
            val assignedRole = if (isOwner) UserRoleType.SUPER_ADMIN else UserRoleType.TEACHER
            val empId = generateCode(assignedRole.prefix)
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@").ifBlank { "Robo Vance User" }

            // Create authoritative role doc first so rules see caller role immediately
            val roleMap = mapOf(
                "userId" to uid,
                "role" to assignedRole.name,
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roleRef.set(roleMap).await()

            val profileMap = mapOf(
                "userId" to uid,
                "employeeId" to empId,
                "fullName" to displayName,
                "email" to (user.email ?: "unknown@robovance.app"),
                "phone" to (user.phoneNumber ?: ""),
                "role" to assignedRole.name,
                "department" to if (isOwner) "Executive Leadership" else "Robotics Education",
                "responsibilities" to if (isOwner) "Unrestricted workspace governance" else "Robotics classroom instruction",
                "photoUrl" to (user.photoUrl?.toString() ?: ""),
                "active" to true,
                "mustChangePassword" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userRef.set(profileMap).await()

            logActivityInternal(uid, displayName, assignedRole.name, "ACCOUNT_INIT", "USER", "Joined Robo Vance workspace as ${assignedRole.label}")
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    employeeId = empId,
                    fullName = displayName,
                    email = user.email ?: "",
                    role = assignedRole.name,
                    department = if (isOwner) "Executive Leadership" else "Robotics Education",
                    active = true,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(fullName: String, phone: String): Result<Unit> =
        safeWrite("users") {
            val uid = requireUserId()
            require(fullName.trim().length in 1..120) { "Full name is required." }
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to fullName.trim(),
                    "phone" to phone.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun updateUserRoleAndStatus(
        targetUid: String,
        newRole: UserRoleType,
        active: Boolean,
        department: String,
        schoolId: String,
        schoolName: String,
    ): Result<Unit> = safeWrite("users/$targetUid", OperationType.UPDATE) {
        requireUserId()
        db.collection("roles").document(targetUid).update(
            mapOf(
                "role" to newRole.name,
                "active" to active,
                "schoolId" to schoolId.take(128),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        db.collection("users").document(targetUid).update(
            mapOf(
                "role" to newRole.name,
                "active" to active,
                "department" to department.trim().take(100),
                "schoolId" to schoolId.take(128),
                "schoolName" to schoolName.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    suspend fun createInvite(
        fullName: String,
        email: String,
        phone: String,
        role: UserRoleType,
        department: String,
        responsibilities: String,
        schoolId: String,
        schoolName: String,
        actor: UserProfile,
    ): Result<IssuedInviteCredentials> = try {
        val uid = requireUserId()
        require(fullName.trim().length in 1..120) { "Full name is required." }
        require(email.trim().length in 3..160 && email.contains("@")) { "Enter a valid email address." }
        val safeRole = if (role == UserRoleType.SUPER_ADMIN) UserRoleType.ADMIN else role
        val empId = generateCode(safeRole.prefix).uppercase(Locale.US)
        val inviteCode = "INV-${Random.nextInt(100000, 999999)}"
        val claimKey = "${empId}_${inviteCode}"
        val inviteRef = db.collection("invitations").document()
        val claimRef = db.collection("inviteClaims").document(claimKey)
        val cleanName = fullName.trim()
        val cleanDept = department.trim().take(100)
        val cleanResp = responsibilities.trim().take(300)
        val cleanSchoolId = schoolId.trim().take(128)
        val cleanSchoolName = schoolName.trim().take(160)

        val inviteMap = mapOf(
            "employeeId" to empId,
            "fullName" to cleanName,
            "email" to email.trim().lowercase(Locale.US),
            "phone" to phone.trim().take(40),
            "role" to safeRole.name,
            "department" to cleanDept,
            "responsibilities" to cleanResp,
            "schoolId" to cleanSchoolId,
            "schoolName" to cleanSchoolName,
            "status" to "PENDING",
            "inviteCode" to inviteCode,
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val claimMap = mapOf(
            "employeeId" to empId,
            "inviteCode" to inviteCode,
            "inviteId" to inviteRef.id,
            "fullName" to cleanName,
            "role" to safeRole.name,
            "department" to cleanDept,
            "responsibilities" to cleanResp,
            "schoolId" to cleanSchoolId,
            "schoolName" to cleanSchoolName,
            "status" to "PENDING",
            "claimedBy" to "",
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )

        db.runBatch { batch ->
            batch.set(inviteRef, inviteMap)
            batch.set(claimRef, claimMap)
        }.await()

        logActivityInternal(uid, actor.fullName, actor.role, "INVITE_CREATED", "USER", "Created ${safeRole.label} ID $empId for $cleanName")
        Result.success(
            IssuedInviteCredentials(
                employeeId = empId,
                inviteCode = inviteCode,
                fullName = cleanName,
                role = safeRole,
                schoolName = cleanSchoolName,
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "invitations")
        Result.failure(e)
    }

    suspend fun claimInviteByIdAndCode(
        user: FirebaseUser,
        rawEmployeeId: String,
        rawInviteCode: String,
    ): Result<UserProfile> {
        val cleanId = rawEmployeeId.trim().uppercase(Locale.US)
        val cleanCode = rawInviteCode.trim().uppercase(Locale.US)
        val idPattern = Regex("^[A-Z0-9\\-]+$")
        if (cleanId.length !in 3..40 || !idPattern.matches(cleanId)) {
            return Result.failure(IllegalArgumentException("Enter a valid Admin-issued ID (e.g. RV-TCH-4821)."))
        }
        if (cleanCode.length !in 4..40 || !idPattern.matches(cleanCode)) {
            return Result.failure(IllegalArgumentException("Enter a valid Invite / Access Code (e.g. INV-593821)."))
        }
        val claimKey = "${cleanId}_${cleanCode}"
        val uid = user.uid
        val claimRef = db.collection("inviteClaims").document(claimKey)
        val userRef = db.collection("users").document(uid)
        val roleRef = db.collection("roles").document(uid)

        return try {
            val claimSnap = claimRef.get().await()
            if (!claimSnap.exists()) {
                return Result.failure(
                    IllegalArgumentException("No matching Admin-issued ID and Invite Code was found. Double-check with your Admin.")
                )
            }
            val claim = claimSnap.toObject(InviteClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Unable to read invitation details."))
            when (claim.status) {
                "ACCEPTED" -> {
                    return if (claim.claimedBy == uid) {
                        val existing = userRef.get().await()
                            .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (existing != null) Result.success(existing)
                        else ensureUserProfile(user)
                    } else {
                        Result.failure(IllegalStateException("This ID and Invite Code has already been claimed by another account."))
                    }
                }
                "DEACTIVATED" -> {
                    return Result.failure(IllegalStateException("This invitation has been deactivated by an Admin."))
                }
            }

            val userSnap = userRef.get().await()
            val roleSnap = roleRef.get().await()
            val existingUser = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            if (existingUser?.roleType == UserRoleType.SUPER_ADMIN) {
                return Result.failure(IllegalStateException("Super Admin accounts cannot be overwritten by an invite code."))
            }

            val assignedRole = UserRoleType.fromRaw(claim.role)
            val resolvedName = claim.fullName.ifBlank {
                user.displayName?.takeIf { it.isNotBlank() } ?: user.email.orEmpty().substringBefore("@").ifBlank { "Robo Vance User" }
            }
            val resolvedDept = claim.department.ifBlank {
                if (assignedRole == UserRoleType.MEMBER) "Operations" else "Robotics Education"
            }
            val resolvedResp = claim.responsibilities.ifBlank {
                if (assignedRole == UserRoleType.MEMBER) "Assigned field & lab operations" else "Robotics classroom instruction"
            }

            db.runBatch { batch ->
                batch.update(
                    claimRef,
                    mapOf(
                        "status" to "ACCEPTED",
                        "claimedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (roleSnap.exists()) {
                    batch.update(
                        roleRef,
                        mapOf(
                            "role" to assignedRole.name,
                            "active" to true,
                            "schoolId" to claim.schoolId,
                            "claimedInviteKey" to claimKey,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    batch.set(
                        roleRef,
                        mapOf(
                            "userId" to uid,
                            "role" to assignedRole.name,
                            "active" to true,
                            "schoolId" to claim.schoolId,
                            "claimedInviteKey" to claimKey,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                if (userSnap.exists()) {
                    batch.update(
                        userRef,
                        mapOf(
                            "employeeId" to claim.employeeId,
                            "fullName" to resolvedName,
                            "role" to assignedRole.name,
                            "department" to resolvedDept,
                            "responsibilities" to resolvedResp,
                            "schoolId" to claim.schoolId,
                            "schoolName" to claim.schoolName,
                            "mustChangePassword" to false,
                            "claimedInviteKey" to claimKey,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    batch.set(
                        userRef,
                        mapOf(
                            "userId" to uid,
                            "employeeId" to claim.employeeId,
                            "fullName" to resolvedName,
                            "email" to (user.email ?: "unknown@robovance.app"),
                            "phone" to (user.phoneNumber ?: ""),
                            "role" to assignedRole.name,
                            "department" to resolvedDept,
                            "responsibilities" to resolvedResp,
                            "schoolId" to claim.schoolId,
                            "schoolName" to claim.schoolName,
                            "photoUrl" to (user.photoUrl?.toString() ?: ""),
                            "active" to true,
                            "mustChangePassword" to false,
                            "claimedInviteKey" to claimKey,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()

            logActivityInternal(
                uid,
                resolvedName,
                assignedRole.name,
                "INVITE_CLAIMED",
                "USER",
                "Activated Admin-issued ID ${claim.employeeId} as ${assignedRole.label}",
            )
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    employeeId = claim.employeeId,
                    fullName = resolvedName,
                    email = user.email ?: "",
                    role = assignedRole.name,
                    department = resolvedDept,
                    responsibilities = resolvedResp,
                    schoolId = claim.schoolId,
                    schoolName = claim.schoolName,
                    active = true,
                    claimedInviteKey = claimKey,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, claimRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateInviteStatus(invite: AccountInvite, status: String): Result<Unit> =
        safeWrite("invitations/${invite.id}", OperationType.UPDATE) {
            requireUserId()
            val invRef = db.collection("invitations").document(invite.id)
            val batch = db.batch()
            batch.update(
                invRef,
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (invite.employeeId.isNotBlank() && invite.inviteCode.isNotBlank()) {
                val claimKey = "${invite.employeeId.uppercase(Locale.US)}_${invite.inviteCode.uppercase(Locale.US)}"
                val claimRef = db.collection("inviteClaims").document(claimKey)
                val claimSnap = claimRef.get().await()
                if (claimSnap.exists()) {
                    batch.update(
                        claimRef,
                        mapOf(
                            "status" to status,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.commit().await()
        }

    internal suspend fun logActivityInternal(
        actorId: String,
        actorName: String,
        actorRole: String,
        action: String,
        targetType: String,
        summary: String,
    ) {
        try {
            db.collection("activityLogs").document().set(
                mapOf(
                    "actorId" to actorId,
                    "actorName" to actorName.take(120),
                    "actorRole" to actorRole.take(40),
                    "action" to action.take(80),
                    "targetType" to targetType.take(60),
                    "summary" to summary.take(400),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activityLogs")
        }
    }

    internal suspend fun safeWrite(
        path: String,
        op: OperationType = OperationType.WRITE,
        block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
