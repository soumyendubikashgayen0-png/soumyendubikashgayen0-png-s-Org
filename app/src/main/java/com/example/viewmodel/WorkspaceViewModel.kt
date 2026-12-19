package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceViewModel(
    val repository: RoboVanceRepository,
    val ops: RoboVanceOpsRepository,
    val seeder: RoboVanceSeedHelper,
    private val currentUser: FirebaseUser,
    private val initialPendingClaim: PendingInviteClaim? = null,
    private val onPendingClaimConsumed: () -> Unit = {},
) : ViewModel() {

    private val uid = currentUser.uid
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _darkMode = MutableStateFlow(false)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _bootstrapError = MutableStateFlow<String?>(null)
    val bootstrapError: StateFlow<String?> = _bootstrapError.asStateFlow()

    private val _lastIssuedInvite = MutableStateFlow<IssuedInviteCredentials?>(null)
    val lastIssuedInvite: StateFlow<IssuedInviteCredentials?> = _lastIssuedInvite.asStateFlow()

    private val _profileReady = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val claim = initialPendingClaim
            if (claim != null) {
                onPendingClaimConsumed()
                val claimResult = repository.claimInviteByIdAndCode(
                    user = currentUser,
                    rawEmployeeId = claim.employeeId,
                    rawInviteCode = claim.inviteCode,
                )
                claimResult.onSuccess { claimedProfile ->
                    _profileReady.value = true
                    _bootstrapError.value = null
                    _toastMessage.value = "Activated ${claimedProfile.employeeId} (${claimedProfile.roleType.label})."
                    return@launch
                }.onFailure { err ->
                    Log.w(TAG, "Pending invite claim failed", err)
                    _toastMessage.value = friendlyErrorMessage(err, err.message ?: "Could not claim that ID and invite code.")
                }
            }
            val result = repository.ensureUserProfile(currentUser)
            result.onSuccess {
                _profileReady.value = true
                _bootstrapError.value = null
            }.onFailure { err ->
                Log.w(TAG, "Profile bootstrap failed", err)
                _bootstrapError.value = friendlyErrorMessage(err, "Unable to initialize your workspace profile.")
            }
        }
    }

    fun retryBootstrap() {
        viewModelScope.launch {
            _bootstrapError.value = null
            repository.ensureUserProfile(currentUser).onSuccess {
                _profileReady.value = true
            }.onFailure { err ->
                _bootstrapError.value = friendlyErrorMessage(err, "Unable to initialize your workspace profile.")
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile>> = _profileReady
        .filter { it }
        .flatMapLatest { repository.observeMyProfile(uid) }
        .filterNotNull()
        .wrapState("profile")

    private val currentProfile: Flow<UserProfile?> = profileState
        .map { (it as? UiState.Success)?.data }
        .distinctUntilChanged { a, b -> a?.role == b?.role && a?.id == b?.id }

    private fun <T> roleStream(
        tag: String,
        builder: (UserProfile) -> Flow<List<T>>,
    ): StateFlow<UiState<List<T>>> = currentProfile
        .filterNotNull()
        .flatMapLatest { builder(it) }
        .wrapState(tag)

    val allUsers: StateFlow<UiState<List<UserProfile>>> = roleStream("users") { profile ->
        if (profile.roleType.isStaffAdmin) repository.observeAllUsers() else flowOf(emptyList())
    }

    val invites: StateFlow<UiState<List<AccountInvite>>> = roleStream("invites") { profile ->
        if (profile.roleType.isStaffAdmin) repository.observeInvites() else flowOf(emptyList())
    }

    val inviteClaims: StateFlow<UiState<List<InviteClaim>>> = roleStream("inviteClaims") { profile ->
        if (profile.roleType.isStaffAdmin) repository.observeInviteClaims() else flowOf(emptyList())
    }

    val schools: StateFlow<UiState<List<School>>> = roleStream("schools") { profile ->
        if (profile.roleType.isStaffAdmin) {
            repository.observeSchools(isAdmin = true, uid = uid)
        } else {
            combine(
                repository.observeSchools(isAdmin = false, uid = uid),
                repository.observeMyRequestedSchools(uid),
            ) { active, requested ->
                (active + requested).distinctBy { it.id }
            }
        }
    }

    val classes: StateFlow<UiState<List<RoboticsClass>>> = roleStream("classes") { profile ->
        repository.observeClasses(profile.roleType.isStaffAdmin, uid)
    }

    val students: StateFlow<UiState<List<Student>>> = roleStream("students") { profile ->
        repository.observeStudents(profile.roleType.isStaffAdmin, uid)
    }

    val attendance: StateFlow<UiState<List<AttendanceRecord>>> = roleStream("attendance") { profile ->
        repository.observeAttendance(profile.roleType.isStaffAdmin, uid)
    }

    val curriculum: StateFlow<UiState<List<CurriculumItem>>> = roleStream("curriculum") { profile ->
        repository.observeCurriculum(profile.roleType.isStaffAdmin)
    }

    val projects: StateFlow<UiState<List<RoboticsProject>>> = roleStream("projects") { profile ->
        repository.observeProjects(profile.roleType.isStaffAdmin)
    }

    val materials: StateFlow<UiState<List<LearningMaterial>>> = roleStream("materials") { profile ->
        repository.observeMaterials(profile.roleType.isStaffAdmin)
    }

    val tasks: StateFlow<UiState<List<StaffTask>>> = roleStream("tasks") { profile ->
        repository.observeTasks(profile.roleType.isStaffAdmin, uid)
    }

    val visits: StateFlow<UiState<List<SchoolVisit>>> = roleStream("visits") { profile ->
        repository.observeVisits(profile.roleType.isStaffAdmin, uid)
    }

    val inventory: StateFlow<UiState<List<InventoryItem>>> = roleStream("inventory") { profile ->
        if (profile.roleType.isStaffAdmin) {
            repository.observeInventoryCatalog(isAdmin = true)
        } else {
            combine(
                repository.observeInventoryCatalog(isAdmin = false),
                repository.observeMyInventoryRequests(uid),
            ) { catalog, mine ->
                (catalog + mine).distinctBy { it.id }
            }
        }
    }

    val expenses: StateFlow<UiState<List<ExpenseClaim>>> = roleStream("expenses") { profile ->
        repository.observeExpenses(profile.roleType.isStaffAdmin, uid)
    }

    val tickets: StateFlow<UiState<List<SupportTicket>>> = roleStream("tickets") { profile ->
        repository.observeTickets(profile.roleType.isStaffAdmin, uid)
    }

    val announcements: StateFlow<UiState<List<Announcement>>> = roleStream("announcements") { profile ->
        repository.observeAnnouncements(profile.roleType.isStaffAdmin)
    }

    val notifications: StateFlow<UiState<List<AppNotification>>> = roleStream("notifications") {
        repository.observeNotifications(uid)
    }

    val events: StateFlow<UiState<List<CompanyEvent>>> = roleStream("events") { profile ->
        repository.observeEvents(profile.roleType.isStaffAdmin)
    }

    val messages: StateFlow<UiState<List<WorkspaceMessage>>> = roleStream("messages") { profile ->
        if (profile.roleType.isStaffAdmin) {
            repository.observeMessages(isAdmin = true, uid = uid)
        } else {
            combine(
                repository.observeGlobalMessages(),
                repository.observeMessages(isAdmin = false, uid = uid),
            ) { global, mine ->
                (global + mine).distinctBy { it.id }
            }
        }
    }

    val activityLogs: StateFlow<UiState<List<ActivityLog>>> = roleStream("logs") { profile ->
        if (profile.roleType.isStaffAdmin) repository.observeActivityLogs() else flowOf(emptyList())
    }

    private fun <T> Flow<T>.wrapState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(friendlyErrorMessage(rootError, "Unable to load $label.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    fun toggleDarkMode() {
        _darkMode.value = !_darkMode.value
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearLastIssuedInvite() {
        _lastIssuedInvite.value = null
    }

    fun createInviteWithCredentials(
        fullName: String,
        email: String,
        phone: String,
        role: UserRoleType,
        department: String,
        responsibilities: String,
        schoolId: String,
        schoolName: String,
        actor: UserProfile,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInvite(
                fullName = fullName,
                email = email,
                phone = phone,
                role = role,
                department = department,
                responsibilities = responsibilities,
                schoolId = schoolId,
                schoolName = schoolName,
                actor = actor,
            )
            _isBusy.value = false
            result.onSuccess { creds ->
                _lastIssuedInvite.value = creds
                _toastMessage.value = "Issued ID ${creds.employeeId} — share credentials below."
            }.onFailure { err ->
                _toastMessage.value = friendlyErrorMessage(err, err.message ?: "Could not create account invite.")
            }
        }
    }

    fun claimInvite(
        employeeId: String,
        inviteCode: String,
        onResult: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimInviteByIdAndCode(
                user = currentUser,
                rawEmployeeId = employeeId,
                rawInviteCode = inviteCode,
            )
            _isBusy.value = false
            result.onSuccess { claimed ->
                val msg = "Activated ${claimed.employeeId} (${claimed.roleType.label})."
                _toastMessage.value = msg
                onResult(true, msg)
            }.onFailure { err ->
                val msg = friendlyErrorMessage(err, err.message ?: "Could not verify that ID and invite code.")
                _toastMessage.value = msg
                onResult(false, msg)
            }
        }
    }

    fun perform(successMessage: String, action: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = action()
            _isBusy.value = false
            result.onSuccess {
                _toastMessage.value = successMessage
            }.onFailure { err ->
                _toastMessage.value = friendlyErrorMessage(err, err.message ?: "Action could not be completed.")
            }
        }
    }

    private companion object {
        const val TAG = "WorkspaceVM"
    }
}

fun <T> UiState<List<T>>.dataOrEmpty(): List<T> =
    (this as? UiState.Success)?.data ?: emptyList()
