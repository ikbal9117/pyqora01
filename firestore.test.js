const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "hatkeboyzktr012@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function validExamPayload(now = new Date(Date.now() - 2000)) {
  return {
    name: "JEE Main & Advanced",
    shortName: "JEE",
    category: "Engineering",
    description: "Joint Entrance Examination for IITs, NITs, and IIITs",
    active: true,
    subjects: ["Physics", "Chemistry", "Mathematics"],
    yearsAvailable: [2020, 2021, 2022, 2023, 2024],
    verifiedPaperCount: 5,
    verifiedQuestionCount: 15,
    displayOrder: 1,
    createdAt: now,
    updatedAt: now,
  };
}

function validQuestionPayload(status = "verified", now = new Date(Date.now() - 2000)) {
  return {
    examId: "jee_main",
    examShortName: "JEE",
    paperId: "jee_main_2023_s1",
    year: 2023,
    shift: "24 Jan Shift 1",
    subjectName: "Physics",
    topicName: "Thermodynamics",
    questionNumber: 1,
    questionText: "An ideal gas undergoes an adiabatic expansion from state A to state B. Which quantity remains constant?",
    normalizedText: "an ideal gas undergoes an adiabatic expansion from state a to state b which quantity remains constant",
    questionType: "MCQ",
    difficulty: "Medium",
    options: ["A) Temperature", "B) PV^gamma", "C) Internal Energy", "D) Pressure"],
    officialAnswer: "B",
    verifiedSolution: "In an adiabatic process for an ideal gas, PV^gamma = constant.",
    conceptTags: ["Adiabatic Process", "Ideal Gas"],
    importantFormulas: ["PV^gamma = constant"],
    verificationStatus: status,
    sourceReference: "NTA Official JEE Main 2023 Paper",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("exams").where("active", "==", true).get());
  await assertFails(unauthDb.collection("questions").where("verificationStatus", "==", "verified").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Admin can create exams & questions; spoofed unverified email admin is rejected", async () => {
  const adminDb = adminContext().firestore();
  const spoofDb = spoofedAdminContext().firestore();
  const studentDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(adminDb.collection("exams").doc("jee_main").set(validExamPayload()));
  await assertSucceeds(adminDb.collection("questions").doc("q_jee_1").set(validQuestionPayload("verified")));
  await assertSucceeds(adminDb.collection("questions").doc("q_jee_draft").set(validQuestionPayload("pending_review")));

  await assertFails(spoofDb.collection("exams").doc("gate_cse").set(validExamPayload()));
  await assertFails(studentDb.collection("questions").doc("q_hacked").set(validQuestionPayload("verified")));
});

test("Students can list only verified questions & active exams (aligned queries)", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("exams").doc("jee_main").set(validExamPayload());
    await ctx.firestore().collection("questions").doc("q_verified").set(validQuestionPayload("verified"));
    await ctx.firestore().collection("questions").doc("q_pending").set(validQuestionPayload("pending_review"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("exams").where("active", "==", true).get());
  await assertSucceeds(aliceDb.collection("questions").where("verificationStatus", "==", "verified").get());
  await assertSucceeds(aliceDb.collection("questions").doc("q_verified").get());

  // Unfiltered queries & pending questions must fail for students
  await assertFails(aliceDb.collection("questions").get());
  await assertFails(aliceDb.collection("questions").doc("q_pending").get());
});

test("User profile enforces strict PII isolation, free plan creation, and prevents planTier escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@example.com",
      primaryExamId: "jee_main",
      selectedExamIds: ["jee_main", "gate_cse"],
      targetExamDate: "2027-01-24",
      onboardingCompleted: true,
      planTier: "free",
      aiCallsToday: 0,
      lastAiResetDate: "2026-11-23",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice can update her exam selection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedExamIds: ["jee_main"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot escalate her planTier or inject ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "premium",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User subcollections (attempts, bookmarks, notes, chat_sessions, messages) enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Attempt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attempts").doc("att_1").set({
      questionId: "q_jee_1",
      examId: "jee_main",
      examShortName: "JEE",
      subjectName: "Physics",
      topicName: "Thermodynamics",
      selectedAnswer: "B",
      correct: true,
      timeTakenSeconds: 42,
      practiceMode: "untimed",
      attemptedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("attempts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("attempts").get());

  // Bookmark
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("q_jee_1").set({
      questionId: "q_jee_1",
      examId: "jee_main",
      examShortName: "JEE",
      subjectName: "Physics",
      topicName: "Thermodynamics",
      year: 2023,
      questionSnippet: "An ideal gas undergoes adiabatic expansion...",
      folderTag: "High Yield",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("q_jee_1").update({
      folderTag: "Revision",
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("q_jee_1").get());

  // StudyNote
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      questionId: "q_jee_1",
      examShortName: "JEE",
      topicName: "Thermodynamics",
      title: "Adiabatic Shortcuts",
      noteText: "Remember TV^(gamma-1) = const and P^(1-gamma) T^gamma = const",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      noteText: "Updated shortcut note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Chat session & messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_sessions").doc("chat_1").set({
      questionId: "q_jee_1",
      examShortName: "JEE",
      title: "Thermodynamics Adiabatic Discussion",
      questionSnapshot: "An ideal gas undergoes adiabatic expansion...",
      lastMessagePreview: "Why is option B correct?",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_sessions").doc("chat_1")
      .collection("messages").doc("msg_1").set({
        role: "user",
        content: "Why is option B correct?",
        hasImage: false,
        createdAt: now,
      })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("chat_sessions").doc("chat_1")
      .collection("messages").get()
  );

  // Reject future tampered timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_future").set({
      title: "Future Note",
      noteText: "Tampered timestamp",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Question reports allow user creation and admin status updates only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("question_reports").doc("rep_1").set({
      userId: ALICE_UID,
      questionId: "q_jee_1",
      examShortName: "JEE",
      reason: "Answer Key Discrepancy",
      details: "Official final key updated option B.",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot mark own report resolved
  await assertFails(
    aliceDb.collection("question_reports").doc("rep_1").update({
      status: "resolved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can resolve report
  await assertSucceeds(
    adminDb.collection("question_reports").doc("rep_1").update({
      status: "resolved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin can create/update/delete Hindi & sub-branch exams; user can store primarySubBranch; TEXT import allowed", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Admin creates Hindi exam with subBranches
  await assertSucceeds(
    adminDb.collection("exams").doc("uppsc_hindi").set({
      ...validExamPayload(now),
      name: "UPPSC (उत्तर प्रदेश लोक सेवा आयोग)",
      shortName: "UPPSC हिंदी",
      language: "Hindi",
      subBranches: ["प्रारंभिक परीक्षा", "मुख्य परीक्षा"],
    })
  );

  // Admin updates subBranches (add/remove)
  await assertSucceeds(
    adminDb.collection("exams").doc("uppsc_hindi").update({
      subBranches: ["CSE", "ECE"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student cannot delete or modify exam sub-branches
  await assertFails(
    aliceDb.collection("exams").doc("uppsc_hindi").update({
      subBranches: [],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("exams").doc("uppsc_hindi").delete());

  // Admin can delete exam
  await assertSucceeds(adminDb.collection("exams").doc("uppsc_hindi").delete());

  // Admin stages question with subBranch & TEXT import audit record
  await assertSucceeds(
    adminDb.collection("questions").doc("q_gate_cse_1").set({
      ...validQuestionPayload("pending_review", now),
      subBranch: "CSE",
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_imports").doc("imp_text_1").set({
      adminUid: ADMIN_UID,
      sourceName: "Normal Text Paste",
      format: "TEXT",
      examId: "gate_cse",
      totalRecords: 2,
      importedCount: 2,
      duplicateSkippedCount: 0,
      status: "pending_review",
      notes: "Parsed from plain text.",
      createdAt: now,
    })
  );

  // User saves primarySubBranch
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@example.com",
      primaryExamId: "gate_cse",
      primarySubBranch: "CSE",
      selectedExamIds: ["gate_cse"],
      onboardingCompleted: true,
      planTier: "free",
      aiCallsToday: 0,
      lastAiResetDate: "2026-11-26",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin can manage exam subjectChapters and bulk delete questions; students cannot", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    adminDb.collection("exams").doc("jee_main").set({
      ...validExamPayload(now),
      subjectChapters: {
        Physics: ["Thermodynamics", "Optics"],
      },
    })
  );

  // Admin can update subjectChapters
  await assertSucceeds(
    adminDb.collection("exams").doc("jee_main").update({
      subjectChapters: {
        Physics: ["Thermodynamics", "Electrostatics"],
        Chemistry: ["Chemical Bonding"],
      },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student cannot update subjectChapters
  await assertFails(
    aliceDb.collection("exams").doc("jee_main").update({
      subjectChapters: { Physics: [] },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seed two questions and test bulk deletion
  await assertSucceeds(adminDb.collection("questions").doc("q_bulk_1").set(validQuestionPayload("pending_review", now)));
  await assertSucceeds(adminDb.collection("questions").doc("q_bulk_2").set(validQuestionPayload("verified", now)));

  // Student cannot delete questions
  await assertFails(aliceDb.collection("questions").doc("q_bulk_1").delete());

  // Admin can batch-delete multiple questions
  const batch = adminDb.batch();
  batch.delete(adminDb.collection("questions").doc("q_bulk_1"));
  batch.delete(adminDb.collection("questions").doc("q_bulk_2"));
  await assertSucceeds(batch.commit());
});


