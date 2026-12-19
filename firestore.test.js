const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_super_admin";
const OWNER_EMAIL = "soumyendubikashgayen0@gmail.com";
const ADMIN_UID = "admin_001";
const MEMBER_UID = "member_001";
const TEACHER_A = "teacher_a";
const TEACHER_B = "teacher_b";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 60000);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = past();
    await db.collection("roles").doc(ADMIN_UID).set({ userId: ADMIN_UID, role: "ADMIN", active: true, updatedAt: ts });
    await db.collection("roles").doc(MEMBER_UID).set({ userId: MEMBER_UID, role: "MEMBER", active: true, updatedAt: ts });
    await db.collection("roles").doc(TEACHER_A).set({ userId: TEACHER_A, role: "TEACHER", active: true, schoolId: "sch_1", updatedAt: ts });
    await db.collection("roles").doc(TEACHER_B).set({ userId: TEACHER_B, role: "TEACHER", active: true, schoolId: "sch_2", updatedAt: ts });
  });
}

test("Unauthenticated users cannot read or write any workspace collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(TEACHER_A).get());
  await assertFails(db.collection("schools").where("status", "==", "ACTIVE").get());
  await assertFails(db.collection("curriculum").where("published", "==", true).get());
  await assertFails(db.collection("tasks").where("assignedTo", "==", MEMBER_UID).get());
  await assertFails(db.collection("classes").doc("cls_1").set({ classCode: "RV-CLS-1", name: "X" }));
});

test("Bootstrapped Super Admin verified email succeeds; spoofed unverified email fails", async () => {
  const ts = past();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: OWNER_EMAIL, email_verified: false }).firestore();

  await assertSucceeds(
    ownerDb.collection("roles").doc(OWNER_UID).set({
      userId: OWNER_UID,
      role: "SUPER_ADMIN",
      active: true,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      employeeId: "RV-SUP-001",
      fullName: "Robo Vance Owner",
      email: OWNER_EMAIL,
      role: "SUPER_ADMIN",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(ownerDb.collection("users").get());

  // Spoofed unverified email cannot assign SUPER_ADMIN or list users
  await assertFails(
    spoofDb.collection("roles").doc("spoof_uid").set({
      userId: "spoof_uid",
      role: "SUPER_ADMIN",
      active: true,
      updatedAt: ts,
    })
  );
  await assertFails(spoofDb.collection("users").get());
});

test("Self-registration restricts non-owner to TEACHER and blocks role escalation and PII scraping", async () => {
  const ts = past();
  const aliceDb = testEnv.authenticatedContext(TEACHER_A, { email: "alice@school.org", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(TEACHER_B, { email: "bob@school.org", email_verified: true }).firestore();

  // Blocked from claiming SUPER_ADMIN or ADMIN
  await assertFails(aliceDb.collection("users").doc(TEACHER_A).set({
    userId: TEACHER_A, employeeId: "RV-TCH-101", fullName: "Alice", email: "alice@school.org",
    role: "ADMIN", active: true, createdAt: ts, updatedAt: ts,
  }));

  // Allowed as TEACHER
  await assertSucceeds(aliceDb.collection("users").doc(TEACHER_A).set({
    userId: TEACHER_A, employeeId: "RV-TCH-101", fullName: "Alice", email: "alice@school.org",
    role: "TEACHER", active: true, createdAt: ts, updatedAt: ts,
  }));

  // Allowed own update of safe profile fields only
  await assertSucceeds(aliceDb.collection("users").doc(TEACHER_A).update({
    fullName: "Alice Mentor",
    phone: "9876543210",
    updatedAt: past(),
  }));

  // Blocked from escalating own role on update
  await assertFails(aliceDb.collection("users").doc(TEACHER_A).update({
    role: "SUPER_ADMIN",
    updatedAt: past(),
  }));

  // Cross-user PII read & collection list denied
  await assertFails(bobDb.collection("users").doc(TEACHER_A).get());
  await assertFails(bobDb.collection("users").get());

  // Reject future timestamp and @DocumentId id field
  await assertFails(bobDb.collection("users").doc(TEACHER_B).set({
    userId: TEACHER_B, employeeId: "RV-TCH-102", fullName: "Bob", email: "bob@school.org",
    role: "TEACHER", active: true, createdAt: future(), updatedAt: future(),
  }));
});

test("Schools approval workflow and teacher isolation for classes, students, attendance", async () => {
  await seedRoles();
  const ts = past();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherADb = testEnv.authenticatedContext(TEACHER_A).firestore();
  const teacherBDb = testEnv.authenticatedContext(TEACHER_B).firestore();

  // Teacher can only request PENDING school
  await assertFails(teacherADb.collection("schools").doc("sch_bad").set({
    schoolCode: "RV-SCH-1002", name: "Instant Active", status: "ACTIVE",
    requestedBy: TEACHER_A, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("schools").doc("sch_1").set({
    schoolCode: "RV-SCH-1001", name: "Sunrise Academy", status: "PENDING",
    requestedBy: TEACHER_A, createdAt: ts, updatedAt: ts,
  }));

  // Admin approves school
  await assertSucceeds(adminDb.collection("schools").doc("sch_1").update({
    status: "ACTIVE",
    updatedAt: past(),
  }));

  // Active school query aligns with rules
  await assertSucceeds(teacherADb.collection("schools").where("status", "==", "ACTIVE").get());
  await assertFails(teacherBDb.collection("schools").get());

  // Teacher A creates class, student, attendance
  await assertSucceeds(teacherADb.collection("classes").doc("cls_1").set({
    classCode: "RV-CLS-501", name: "Grade 6 Robotics", level: 6, projectType: "Line Follower",
    schoolId: "sch_1", schoolName: "Sunrise Academy", teacherId: TEACHER_A,
    teacherName: "Alice", archived: false, studentCount: 0, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("students").doc("stu_1").set({
    name: "Rohan Das", rollNumber: "01", classId: "cls_1", className: "Grade 6 Robotics",
    schoolId: "sch_1", teacherId: TEACHER_A, guardianContact: "9999999999",
    createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("attendance").doc("att_1").set({
    classId: "cls_1", className: "Grade 6 Robotics", schoolId: "sch_1",
    teacherId: TEACHER_A, date: "2026-12-18", presentCount: 1, absentCount: 0,
    presentStudentIds: ["stu_1"], absentStudentIds: [], createdAt: ts, updatedAt: ts,
  }));

  // Teacher A filtered queries succeed
  await assertSucceeds(teacherADb.collection("classes").where("teacherId", "==", TEACHER_A).get());
  await assertSucceeds(teacherADb.collection("students").where("teacherId", "==", TEACHER_A).get());

  // Teacher B cannot access Teacher A's private records or run unfiltered queries
  await assertFails(teacherBDb.collection("classes").doc("cls_1").get());
  await assertFails(teacherBDb.collection("students").doc("stu_1").get());
  await assertFails(teacherBDb.collection("classes").get());
});

test("Curriculum, Projects, Learning Materials visibility and write protection", async () => {
  await seedRoles();
  const ts = past();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_A).firestore();

  await assertSucceeds(adminDb.collection("curriculum").doc("cur_1").set({
    classLevel: 6, unitNumber: 1, unitTitle: "Sensors", lessonTitle: "Ultrasonic Basics",
    published: true, createdBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(adminDb.collection("curriculum").doc("cur_draft").set({
    classLevel: 6, unitNumber: 2, unitTitle: "Draft", lessonTitle: "Hidden Draft",
    published: false, createdBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));

  // Teacher sees published, cannot see draft, cannot write
  await assertSucceeds(teacherDb.collection("curriculum").where("published", "==", true).get());
  await assertFails(teacherDb.collection("curriculum").doc("cur_draft").get());
  await assertFails(teacherDb.collection("curriculum").get());
  await assertFails(teacherDb.collection("curriculum").doc("cur_x").set({
    classLevel: 6, unitNumber: 3, unitTitle: "Hack", lessonTitle: "Unauthorized",
    published: true, createdBy: TEACHER_A, createdAt: ts, updatedAt: ts,
  }));

  // Materials
  await assertSucceeds(adminDb.collection("learningMaterials").doc("mat_1").set({
    title: "Arduino Intro Slides", fileType: "PPTX", classLevel: 6,
    published: true, uploadedBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherDb.collection("learningMaterials").where("published", "==", true).get());
});

test("Company Member tasks, visits, expenses, inventory requests enforce strict ownership", async () => {
  await seedRoles();
  const ts = past();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_A).firestore();

  // Admin assigns task
  await assertSucceeds(adminDb.collection("tasks").doc("task_1").set({
    title: "Deliver Arduino Kits", assignedTo: MEMBER_UID, assignedToName: "Staff 1",
    status: "PENDING", createdBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));

  // Member updates status and notes
  await assertSucceeds(memberDb.collection("tasks").doc("task_1").update({
    status: "IN_PROGRESS", notes: "On the way to school", updatedAt: past(),
  }));

  // Member completes task; subsequent edit blocked (terminal state lock)
  await assertSucceeds(memberDb.collection("tasks").doc("task_1").update({
    status: "COMPLETED", notes: "Handed over 10 kits", updatedAt: past(),
  }));
  await assertFails(memberDb.collection("tasks").doc("task_1").update({
    status: "IN_PROGRESS", updatedAt: past(),
  }));

  // Member filtered query succeeds, teacher denied
  await assertSucceeds(memberDb.collection("tasks").where("assignedTo", "==", MEMBER_UID).get());
  await assertFails(teacherDb.collection("tasks").doc("task_1").get());

  // Expense: member submits PENDING, cannot self-approve
  await assertSucceeds(memberDb.collection("expenses").doc("exp_1").set({
    memberId: MEMBER_UID, memberName: "Staff 1", amount: 450, category: "Travel",
    status: "PENDING", createdAt: ts, updatedAt: ts,
  }));
  await assertFails(memberDb.collection("expenses").doc("exp_1").update({
    status: "APPROVED", updatedAt: past(),
  }));
  await assertSucceeds(adminDb.collection("expenses").doc("exp_1").update({
    status: "APPROVED", reviewedBy: ADMIN_UID, updatedAt: past(),
  }));

  // Inventory catalog + member request
  await assertSucceeds(adminDb.collection("inventory").doc("inv_1").set({
    name: "Arduino UNO R3", category: "Controller", quantity: 40, condition: "GOOD",
    catalogItem: true, requestStatus: "NONE", createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(memberDb.collection("inventory").where("catalogItem", "==", true).get());
  await assertSucceeds(memberDb.collection("inventory").doc("req_1").set({
    name: "ESP32 DevKit", category: "Controller", quantity: 5, condition: "GOOD",
    catalogItem: false, requestedBy: MEMBER_UID, requestStatus: "PENDING", createdAt: ts, updatedAt: ts,
  }));

  // School visit submission
  await assertSucceeds(memberDb.collection("schoolVisits").doc("vis_1").set({
    memberId: MEMBER_UID, schoolId: "sch_1", visitDate: "2026-12-18",
    purpose: "Kit Setup", status: "SUBMITTED", createdAt: ts, updatedAt: ts,
  }));
});

test("Messages, announcements, events, and activity logs enforce isolation", async () => {
  await seedRoles();
  const ts = past();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const teacherADb = testEnv.authenticatedContext(TEACHER_A).firestore();
  const teacherBDb = testEnv.authenticatedContext(TEACHER_B).firestore();

  await assertSucceeds(teacherADb.collection("messages").doc("msg_1").set({
    threadUserId: TEACHER_A, senderId: TEACHER_A, participants: [TEACHER_A, "admin"],
    body: "Need 2 servo motors", read: false, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("messages").where("participants", "array-contains", TEACHER_A).get());
  await assertFails(teacherBDb.collection("messages").doc("msg_1").get());

  // Everyone (global broadcast) chat: Admin sends -> Teacher A, Teacher B, and Member can read & reply
  const memberDb = testEnv.authenticatedContext(MEMBER_UID).firestore();
  await assertSucceeds(adminDb.collection("messages").doc("msg_all_1").set({
    threadUserId: "ALL", senderId: ADMIN_UID, senderName: "Admin", senderRole: "ADMIN",
    recipientId: "ALL", participants: ["ALL", ADMIN_UID],
    body: "Training starts tomorrow at 10 AM", read: false, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("messages").where("threadUserId", "==", "ALL").get());
  await assertSucceeds(teacherBDb.collection("messages").where("threadUserId", "==", "ALL").get());
  await assertSucceeds(memberDb.collection("messages").where("threadUserId", "==", "ALL").get());
  await assertSucceeds(teacherBDb.collection("messages").doc("msg_all_2").set({
    threadUserId: "ALL", senderId: TEACHER_B, senderName: "Teacher B", senderRole: "TEACHER",
    recipientId: "ALL", participants: ["ALL", TEACHER_B],
    body: "Confirmed, joining!", read: false, createdAt: ts, updatedAt: ts,
  }));
  // Private thread still stays isolated
  await assertFails(teacherBDb.collection("messages").doc("msg_1").get());

  await assertSucceeds(adminDb.collection("announcements").doc("ann_1").set({
    title: "Winter Workshop", message: "Training starts Monday", audience: "ALL",
    createdBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("announcements").where("audience", "==", "ALL").get());

  await assertSucceeds(adminDb.collection("events").doc("evt_1").set({
    title: "Robotics Training", eventType: "TRAINING", date: "2026-12-22",
    visibility: "ALL", createdBy: ADMIN_UID, createdAt: ts, updatedAt: ts,
  }));
  await assertSucceeds(teacherADb.collection("events").where("visibility", "==", "ALL").get());

  await assertSucceeds(teacherADb.collection("activityLogs").doc("log_1").set({
    actorId: TEACHER_A, action: "CREATE_CLASS", summary: "Created Grade 6 Robotics", createdAt: ts,
  }));
  await assertFails(teacherADb.collection("activityLogs").get());
  await assertSucceeds(adminDb.collection("activityLogs").get());
});

test("Teachers and members can atomically claim an Admin-issued ID once; replay and listing denied", async () => {
  await seedRoles();
  const ts = past();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const newUserUid = "new_teacher_uid";
  const newUserDb = testEnv.authenticatedContext(newUserUid, { email: "newteacher@school.edu", email_verified: true }).firestore();
  const claimKey = "RV-TCH-4821_INV-593821";

  // Admin creates claim record
  await assertSucceeds(adminDb.collection("inviteClaims").doc(claimKey).set({
    employeeId: "RV-TCH-4821",
    inviteCode: "INV-593821",
    inviteId: "inv_4821",
    fullName: "Priya Sharma",
    role: "TEACHER",
    department: "Robotics Education",
    responsibilities: "Grade 6-8 Labs",
    schoolId: "sch_1",
    schoolName: "Sunrise Academy",
    status: "PENDING",
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Non-admin cannot enumerate inviteClaims
  await assertFails(newUserDb.collection("inviteClaims").get());

  // Exact key lookup succeeds
  await assertSucceeds(newUserDb.collection("inviteClaims").doc(claimKey).get());

  // Atomic batch claim sets claim ACCEPTED + role + user profile together
  const batch = newUserDb.batch();
  batch.update(newUserDb.collection("inviteClaims").doc(claimKey), {
    status: "ACCEPTED",
    claimedBy: newUserUid,
    updatedAt: ts,
  });
  batch.set(newUserDb.collection("roles").doc(newUserUid), {
    userId: newUserUid,
    role: "TEACHER",
    active: true,
    schoolId: "sch_1",
    claimedInviteKey: claimKey,
    updatedAt: ts,
  });
  batch.set(newUserDb.collection("users").doc(newUserUid), {
    userId: newUserUid,
    employeeId: "RV-TCH-4821",
    fullName: "Priya Sharma",
    email: "newteacher@school.edu",
    role: "TEACHER",
    department: "Robotics Education",
    responsibilities: "Grade 6-8 Labs",
    schoolId: "sch_1",
    schoolName: "Sunrise Academy",
    active: true,
    mustChangePassword: false,
    claimedInviteKey: claimKey,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Replay by another user fails because status is now ACCEPTED
  const hijackDb = testEnv.authenticatedContext("hijack_uid", { email: "bad@evil.com", email_verified: true }).firestore();
  await assertFails(
    hijackDb.collection("inviteClaims").doc(claimKey).update({
      status: "ACCEPTED",
      claimedBy: "hijack_uid",
      updatedAt: past(),
    })
  );
});

