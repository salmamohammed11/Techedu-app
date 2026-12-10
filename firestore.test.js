const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice_123";
const TEACHER_UID = "teacher_bob_456";
const OTHER_UID = "outsider_eve_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any TechEdu collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauthDb.collection("directory").where("school", "==", "WE School").get());
  await assertFails(unauthDb.collection("lessons").where("school", "in", ["WE School", ""]).get());
  await assertFails(unauthDb.collection("quizzes").where("school", "in", ["WE School", ""]).get());
  await assertFails(
    unauthDb.collection("lessons").doc("lesson_1").set({
      authorUid: TEACHER_UID,
      authorName: "Mr. Bob",
      school: "WE School",
      subject: "Network",
      title: "Unauth Lesson",
      description: "Desc",
      grades: ["1st Year"],
      durationMins: 15,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile & DirectoryEntry: owner create/update succeeds, cross-user & bad fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Student profile create matching TechEduRepository.saveUserProfileAndDirectory
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      role: "student",
      fullName: "Alice Hassan",
      email: "alice@techedu.app",
      nationalId: "30501011234567",
      memberCode: "S-4821",
      school: "WE School",
      grade: "2nd Year",
      specialization: "Network",
      subjects: [],
      grades: [],
      setupDone: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Directory entry create
  await assertSucceeds(
    aliceDb.collection("directory").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "Alice Hassan",
      role: "student",
      school: "WE School",
      memberCode: "S-4821",
      grade: "2nd Year",
      specialization: "Network",
      subjects: [],
      grades: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner partial update succeeds (preserving createdAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).update({
      fullName: "Alice M. Hassan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt change must fail
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp tampered must fail
  await assertFails(
    aliceDb.collection("users").doc("tamper_user").set({
      userId: STUDENT_UID,
      role: "student",
      fullName: "Alice",
      email: "alice@techedu.app",
      memberCode: "S-1111",
      setupDone: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // @DocumentId `id` key inside payload must fail
  await assertFails(
    bobDb.collection("users").doc(TEACHER_UID).set({
      id: TEACHER_UID,
      userId: TEACHER_UID,
      role: "teacher",
      fullName: "Bob Teacher",
      email: "bob@techedu.app",
      memberCode: "T-1001",
      setupDone: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user PII read or write must fail
  await assertFails(bobDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(bobDb.collection("users").doc(STUDENT_UID).update({ fullName: "Hacked" }));
});

test("Directory queries: filtered by school succeeds; unfiltered list fails", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("directory").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Mr. Bob",
      role: "teacher",
      school: "WE School",
      memberCode: "T-1001",
      subjects: ["Network", "AI"],
      grades: ["1st Year", "2nd Year"],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  // Exact Kotlin query: db.collection("directory").whereEqualTo("school", school)
  await assertSucceeds(
    aliceDb.collection("directory").where("school", "==", "WE School").get()
  );

  // Unfiltered list must be rejected
  await assertFails(aliceDb.collection("directory").get());
});

test("Lessons & Quizzes: teacher publish/update, student school+general queries, cross-author isolation", async () => {
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Teacher creates lesson
  await assertSucceeds(
    teacherDb.collection("lessons").doc("lesson_net_1").set({
      authorUid: TEACHER_UID,
      authorName: "Mr. Bob",
      school: "WE School",
      subject: "Network",
      title: "OSI 7 Layers",
      description: "Deep dive into OSI layers",
      grades: ["2nd Year"],
      durationMins: 25,
      videoName: "osi.mp4",
      pdfName: "osi_notes.pdf",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher creates quiz
  await assertSucceeds(
    teacherDb.collection("quizzes").doc("quiz_net_1").set({
      authorUid: TEACHER_UID,
      authorName: "Mr. Bob",
      school: "WE School",
      subject: "Network",
      title: "OSI Quiz",
      durationMins: 10,
      grades: ["2nd Year"],
      questions: [
        {
          prompt: "How many layers in OSI?",
          options: ["4", "5", "7", "8"],
          correctIndex: 2,
        },
      ],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Exact Kotlin queries: .whereIn("school", listOf(school, ""))
  await assertSucceeds(
    studentDb.collection("lessons").where("school", "in", ["WE School", ""]).get()
  );
  await assertSucceeds(
    studentDb.collection("quizzes").where("school", "in", ["WE School", ""]).get()
  );

  // Unfiltered collection queries must fail
  await assertFails(studentDb.collection("lessons").get());
  await assertFails(studentDb.collection("quizzes").get());

  // Student cannot edit or delete teacher's lesson/quiz
  await assertFails(
    studentDb.collection("lessons").doc("lesson_net_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(studentDb.collection("quizzes").doc("quiz_net_1").delete());

  // Author can update own lesson preserving authorUid & createdAt
  await assertSucceeds(
    teacherDb.collection("lessons").doc("lesson_net_1").update({
      title: "OSI 7 Layers (Updated)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("LessonProgress, QuizResults & QuizAttempts: owner-scoped writes and school attempt summary queries", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Mark lesson opened
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("lessonProgress")
      .doc("lesson_net_1")
      .set({
        lessonId: "lesson_net_1",
        completed: false,
        lastOpenedAt: ts,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Mark lesson completed (partial update)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("lessonProgress")
      .doc("lesson_net_1")
      .update({
        completed: true,
        lastOpenedAt: new Date(Date.now() - 1000),
        completedAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Quiz result + non-PII school summary
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("quizResults")
      .doc("res_1")
      .set({
        quizId: "quiz_net_1",
        quizTitle: "OSI Quiz",
        subject: "Network",
        school: "WE School",
        score: 1,
        total: 1,
        durationSec: 45,
        createdAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("quizAttempts").doc("att_1").set({
      studentUid: STUDENT_UID,
      school: "WE School",
      subject: "Network",
      quizId: "quiz_net_1",
      score: 1,
      total: 1,
      createdAt: ts,
    })
  );

  // Teacher reads school quiz attempts
  await assertSucceeds(
    teacherDb.collection("quizAttempts").where("school", "==", "WE School").get()
  );

  // Cross-user access to Alice's subcollections fails
  await assertFails(
    teacherDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("quizResults")
      .get()
  );
  // QuizResults & QuizAttempts are immutable once created
  await assertFails(
    aliceDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("quizResults")
      .doc("res_1")
      .update({ score: 99 })
  );
  await assertFails(aliceDb.collection("quizAttempts").doc("att_1").delete());
});

test("Conversations & ChatMessages: participant-only access and contactMessages owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const participants = [STUDENT_UID, TEACHER_UID].sort();
  const convId = participants.join("_");

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).set({
      participantUids: participants,
      participantNames: { [STUDENT_UID]: "Alice", [TEACHER_UID]: "Mr. Bob" },
      school: "WE School",
      lastMessage: "Hello Mr. Bob",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .doc("msg_1")
      .set({
        senderUid: STUDENT_UID,
        senderName: "Alice",
        participantUids: participants,
        text: "Hello Mr. Bob",
        createdAt: ts,
      })
  );

  // Teacher can query conversations and messages where participantUids array-contains TEACHER_UID
  await assertSucceeds(
    teacherDb
      .collection("conversations")
      .where("participantUids", "array-contains", TEACHER_UID)
      .get()
  );
  await assertSucceeds(
    teacherDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("participantUids", "array-contains", TEACHER_UID)
      .get()
  );

  // Outsider cannot read conversation, list/get messages, or inject a message into convId
  await assertFails(outsiderDb.collection("conversations").doc(convId).get());
  await assertFails(
    outsiderDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    outsiderDb.collection("conversations").doc(convId).collection("messages").get()
  );
  await assertFails(
    outsiderDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("participantUids", "array-contains", STUDENT_UID)
      .get()
  );
  await assertFails(
    outsiderDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .doc("msg_inject")
      .set({
        senderUid: OTHER_UID,
        senderName: "Eve",
        participantUids: [OTHER_UID, STUDENT_UID],
        text: "Spoofed injection",
        createdAt: ts,
      })
  );

  // Support contact message
  await assertSucceeds(
    aliceDb.collection("contactMessages").doc("support_1").set({
      userId: STUDENT_UID,
      name: "Alice",
      email: "alice@techedu.app",
      message: "Great app!",
      createdAt: ts,
    })
  );
  await assertFails(outsiderDb.collection("contactMessages").doc("support_1").get());
});
