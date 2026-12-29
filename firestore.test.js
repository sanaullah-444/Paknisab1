const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_1";
const BOB_UID = "bob_teacher_2";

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

test("Unauthenticated users cannot read or write any user-scoped collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("books").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("books").doc("b1").set({
      userId: ALICE_UID,
      title: "Science Class 5",
      provinceCode: "KP",
      boardName: "KPTBB",
      gradeLevel: "Class 5",
      subject: "General Science",
      language: "English",
      sourceType: "PDF",
      summary: "Summary",
      chapterCount: 1,
      questionCount: 5,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated owner can create and update profile with valid province & post", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ustad Tariq",
      selectedProvince: "KP",
      preferredPost: "PST",
      schoolName: "GPS Peshawar",
      languageCode: "EN",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedProvince: "PUNJAB",
      preferredPost: "SST",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid province code
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedProvince: "UNKNOWN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can create book and child chapter; rejects orphan chapter or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Orphan chapter without parent book must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("books")
      .doc("missing_book")
      .collection("chapters")
      .doc("ch_1")
      .set({
        userId: ALICE_UID,
        bookId: "missing_book",
        chapterNumber: 1,
        title: "Matter",
        digitalText: "Matter has mass and occupies space.",
        keyPoints: ["Solid, liquid, gas"],
        mcqs: [{ question: "Q1?", options: ["A", "B", "C", "D"], correctIndex: 0, explanation: "Because." }],
        shortQuestions: [{ question: "Define matter.", answer: "Anything with mass." }],
        longQuestions: [{ question: "Explain states.", outline: "Discuss 3 states." }],
        createdAt: past,
        updatedAt: past,
      })
  );

  // Create book
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1").set({
      userId: ALICE_UID,
      title: "KP General Science 5",
      provinceCode: "KP",
      boardName: "KPTBB",
      gradeLevel: "Class 5",
      subject: "General Science",
      language: "English",
      sourceType: "PDF",
      summary: "Digitized KP Class 5 Science",
      chapterCount: 1,
      questionCount: 3,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Create child chapter
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("books")
      .doc("book_1")
      .collection("chapters")
      .doc("ch_1")
      .set({
        userId: ALICE_UID,
        bookId: "book_1",
        chapterNumber: 1,
        title: "Classification of Living Things",
        digitalText: "Living organisms are classified into five kingdoms.",
        keyPoints: ["Monera", "Protista", "Fungi"],
        mcqs: [{ question: "How many kingdoms?", options: ["2", "3", "4", "5"], correctIndex: 3, explanation: "Five kingdoms." }],
        shortQuestions: [{ question: "Name two kingdoms.", answer: "Plantae and Animalia." }],
        longQuestions: [{ question: "Describe vertebrates.", outline: "Fish, amphibians, reptiles, birds, mammals." }],
        createdAt: past,
        updatedAt: past,
      })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1").collection("chapters").get()
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("books").doc("book_1").delete());
});

test("Papers, studyNotes, and mockAttempts enforce schema, bounds, and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("papers").doc("paper_1").set({
      userId: ALICE_UID,
      title: "Mid Term Science Paper",
      schoolName: "GHS Mardan",
      provinceCode: "KP",
      gradeLevel: "Class 5",
      subject: "General Science",
      language: "English",
      durationMinutes: 90,
      totalMarks: 50,
      mcqSection: [{ question: "Q1", options: ["A", "B", "C", "D"], correctIndex: 1, explanation: "Exp" }],
      shortSection: [{ question: "SQ1", answer: "Ans1" }],
      longSection: [{ question: "LQ1", outline: "Outline1" }],
      formattedPaperText: "Section A...",
      answerKeyText: "1. B",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyNotes").doc("note_1").set({
      userId: ALICE_UID,
      title: "PST Pedagogy Essentials",
      provinceCode: "KP",
      postCode: "PST",
      subject: "Pedagogy",
      language: "Bilingual",
      summary: "Core teaching methods for ETEA PST.",
      bulletPoints: ["Bloom's Taxonomy", "Lesson Planning"],
      fullContent: "Detailed pedagogy notes...",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mockAttempts").doc("att_1").set({
      userId: ALICE_UID,
      title: "ETEA PST Mock 1",
      provinceCode: "KP",
      postCode: "PST",
      subject: "All Subjects",
      totalQuestions: 20,
      correctCount: 16,
      scorePercent: 80,
      timeSpentSeconds: 600,
      weakTopics: ["English Grammar"],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject impossible score > totalQuestions
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("mockAttempts").doc("att_bad").set({
      userId: ALICE_UID,
      title: "Cheated",
      provinceCode: "KP",
      postCode: "PST",
      subject: "All Subjects",
      totalQuestions: 10,
      correctCount: 15,
      scorePercent: 100,
      timeSpentSeconds: 10,
      weakTopics: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyNotes").doc("note_future").set({
      userId: ALICE_UID,
      title: "Future",
      provinceCode: "KP",
      postCode: "CT",
      subject: "Science",
      language: "English",
      summary: "Summary",
      bulletPoints: [],
      fullContent: "Content",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob cannot read Alice's papers, notes, or mock attempts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("papers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("studyNotes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mockAttempts").get());
});
