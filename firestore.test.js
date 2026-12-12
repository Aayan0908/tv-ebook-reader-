const test = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "gen-lang-client-0825029809";
const DATABASE_ID = "ai-studio-android-tvebookr-15778be5-f014-4e02-981b-ec6015e324c2";
const RULES_PATH = "./firestore.rules";

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: "127.0.0.1",
      port: 8085,
      rules: fs.readFileSync(RULES_PATH, "utf8"),
    },
  });
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

function dbFor(uid) {
  if (!uid) {
    return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  }
  return testEnv.authenticatedContext(uid).firestore(DATABASE_ID);
}

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validUserProfile(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    email: `${uid}@example.com`,
    displayName: "Reader User",
    photoUrl: "https://example.com/avatar.png",
    deviceName: "Google TV Streamer",
    lastSyncTimestamp: 1700000000000,
    syncedBooksCount: 3,
    syncedBookmarksCount: 5,
    syncedPositionsCount: 2,
    syncedHighlightsCount: 4,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validLibraryBook(uid, bookId = "book_dune_1965", overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    bookId,
    title: "Dune",
    author: "Frank Herbert",
    format: "EPUB",
    source: "SMB",
    sourceDetails: "Living Room NAS: books/dune.epub",
    fileUri: "/data/user/0/app/files/smb_downloads/dune.epub",
    fileSize: 2048000,
    coverColorHex: "#2563EB",
    currentPage: 42,
    totalPages: 400,
    progress: 0.105,
    lastReadTimestamp: 1700000000000,
    synopsis: "Desert planet Arrakis.",
    series: "Dune Chronicles",
    seriesIndex: 1,
    genres: ["Sci-Fi", "Classic"],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validBookmark(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    bookId: "book_dune_1965",
    page: 42,
    title: "Chapter 3",
    previewSnippet: "Fear is the mind-killer.",
    note: "Key quote",
    timestamp: 1700000000000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPosition(uid, bookId = "book_dune_1965", overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    bookId,
    filePath: "/books/dune.epub",
    lastPage: 42,
    totalPages: 400,
    progressPercentage: 10.5,
    lastReadTimestamp: 1700000000000,
    finished: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validHighlight(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    bookId: "book_dune_1965",
    bookTitle: "Dune",
    page: 42,
    textSnippet: "I must not fear.",
    note: "Litany",
    color: "YELLOW",
    chapterTitle: "Chapter 3",
    timestamp: 1700000000000,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("unauthenticated users cannot read or write any collection", async () => {
  const unauth = dbFor(null);
  await assertFails(unauth.doc("users/alice").get());
  await assertFails(unauth.doc("users/alice").set(validUserProfile("alice")));
  await assertFails(unauth.collection("users/alice/library_books").get());
  await assertFails(unauth.doc("users/alice/library_books/b1").set(validLibraryBook("alice", "b1")));
  await assertFails(unauth.doc("users/alice/bookmarks/bm1").get());
  await assertFails(unauth.collection("users/alice/bookmarks").get());
  await assertFails(unauth.doc("users/alice/bookmarks/bm1").set(validBookmark("alice")));
  await assertFails(unauth.doc("users/alice/reading_positions/b1").set(validPosition("alice", "b1")));
  await assertFails(unauth.doc("users/alice/highlights/h1").set(validHighlight("alice")));
});

test("owner can manage personal account sync state and library_books; list on /users denied", async () => {
  const alice = dbFor("alice");
  const profileRef = alice.doc("users/alice");

  // Blanket list on root users collection must fail
  await assertFails(alice.collection("users").get());

  await assertSucceeds(profileRef.set(validUserProfile("alice")));
  const profileSnap = await assertSucceeds(profileRef.get());
  assert.equal(profileSnap.exists, true);
  assert.equal(profileSnap.data().syncedBooksCount, 3);

  await assertSucceeds(
    profileRef.update({
      syncedBooksCount: 4,
      lastSyncTimestamp: 1700000009000,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    profileRef.update({
      createdAt: new Date(1000),
      updatedAt: pastDate(1000),
    })
  );

  const bookRef = alice.doc("users/alice/library_books/book_dune_1965");
  await assertSucceeds(bookRef.set(validLibraryBook("alice", "book_dune_1965")));
  const bookList = await assertSucceeds(alice.collection("users/alice/library_books").get());
  assert.equal(bookList.size, 1);

  await assertSucceeds(
    bookRef.update({
      currentPage: 100,
      progress: 0.25,
      genres: ["Sci-Fi", "Adventure"],
      updatedAt: pastDate(1000),
    })
  );

  // Mismatched bookId or oversized genres list rejected
  await assertFails(
    alice.doc("users/alice/library_books/wrong_id").set(validLibraryBook("alice", "book_dune_1965"))
  );
  await assertFails(
    alice.doc("users/alice/library_books/too_many_genres").set(
      validLibraryBook("alice", "too_many_genres", {
        genres: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
      })
    )
  );
});

test("owner can create, read, list, update (preserving createdAt/userId), and delete bookmarks", async () => {
  const alice = dbFor("alice");
  const ref = alice.doc("users/alice/bookmarks/bm1");

  await assertSucceeds(ref.set(validBookmark("alice")));
  const snap = await assertSucceeds(ref.get());
  assert.equal(snap.exists, true);
  assert.equal(snap.data().page, 42);

  const listSnap = await assertSucceeds(alice.collection("users/alice/bookmarks").get());
  assert.equal(listSnap.size, 1);

  await assertSucceeds(
    ref.update({
      note: "Updated note",
      page: 45,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    ref.update({
      createdAt: new Date(1000),
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("owner can create and update reading_positions and highlights; invalid fields fail", async () => {
  const alice = dbFor("alice");
  const posRef = alice.doc("users/alice/reading_positions/book_dune_1965");
  await assertSucceeds(posRef.set(validPosition("alice", "book_dune_1965")));
  await assertSucceeds(
    posRef.update({
      lastPage: 400,
      progressPercentage: 100.0,
      finished: true,
      updatedAt: pastDate(1000),
    })
  );

  // Mismatched bookId must fail
  await assertFails(
    alice.doc("users/alice/reading_positions/other_id").set(validPosition("alice", "book_dune_1965"))
  );

  const hlRef = alice.doc("users/alice/highlights/hl_1");
  await assertSucceeds(hlRef.set(validHighlight("alice")));
  // Invalid color enum fails
  await assertFails(
    alice.doc("users/alice/highlights/hl_bad").set(validHighlight("alice", { color: "PURPLE" }))
  );
  // Extra "id" field fails hasOnly check
  await assertFails(
    alice.doc("users/alice/highlights/hl_extra").set(validHighlight("alice", { id: "hl_extra" }))
  );
  // Future timestamp fails
  await assertFails(
    alice.doc("users/alice/bookmarks/bm_future").set(
      validBookmark("alice", { createdAt: new Date(Date.now() + 86400000) })
    )
  );
});

test("cross-user access is strictly denied for get, list, create, update, and delete", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore(DATABASE_ID);
    await adminDb.doc("users/alice").set(validUserProfile("alice"));
    await adminDb.doc("users/alice/library_books/b1").set(validLibraryBook("alice", "b1"));
    await adminDb.doc("users/alice/bookmarks/bm1").set(validBookmark("alice"));
  });

  const bob = dbFor("bob");
  await assertFails(bob.doc("users/alice").get());
  await assertFails(bob.doc("users/alice").set(validUserProfile("alice")));
  await assertFails(bob.doc("users/alice/library_books/b1").get());
  await assertFails(bob.collection("users/alice/library_books").get());
  await assertFails(bob.doc("users/alice/bookmarks/bm1").get());
  await assertFails(bob.collection("users/alice/bookmarks").get());
  await assertFails(bob.doc("users/alice/bookmarks/bm2").set(validBookmark("bob")));
  await assertFails(
    bob.doc("users/alice/bookmarks/bm1").update({ note: "hijack", updatedAt: pastDate(1000) })
  );
  await assertFails(bob.doc("users/alice/bookmarks/bm1").delete());
});
