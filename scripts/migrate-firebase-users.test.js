const test = require('node:test');
const assert = require('node:assert');
const {
  EXPECTED_PROJECT_ID,
  EXPECTED_PROJECT_NUMBER,
  parseArgs,
  verifyProject,
  runMigration
} = require('./migrate-firebase-users');

// Mock logger that captures messages without printing to stdout
function createMockLogger() {
  const logs = [];
  const errors = [];
  return {
    logs,
    errors,
    log: (...args) => logs.push(args.join(' ')),
    error: (...args) => errors.push(args.join(' '))
  };
}

test('parseArgs: defaults to dry-run mode when no arguments provided', () => {
  const parsed = parseArgs([]);
  assert.strictEqual(parsed.isDryRun, true);
  assert.strictEqual(parsed.isApply, false);
});

test('parseArgs: accepts explicit --dry-run flag', () => {
  const parsed = parseArgs(['--dry-run']);
  assert.strictEqual(parsed.isDryRun, true);
  assert.strictEqual(parsed.isApply, false);
});

test('parseArgs: accepts explicit --apply flag', () => {
  const parsed = parseArgs(['--apply']);
  assert.strictEqual(parsed.isDryRun, false);
  assert.strictEqual(parsed.isApply, true);
});

test('parseArgs: handles --help and -h flags', () => {
  assert.strictEqual(parseArgs(['--help']).showHelp, true);
  assert.strictEqual(parseArgs(['-h']).showHelp, true);
});

test('parseArgs: rejects conflicting --dry-run and --apply flags', () => {
  assert.throws(
    () => parseArgs(['--dry-run', '--apply']),
    /Conflicting flags: cannot specify both --dry-run and --apply/
  );
});

test('parseArgs: rejects unknown flags or arguments', () => {
  assert.throws(
    () => parseArgs(['--unknown-flag']),
    /Unknown argument\(s\): --unknown-flag/
  );
  assert.throws(
    () => parseArgs(['unexpected_positional']),
    /Unknown argument\(s\): unexpected_positional/
  );
});

test('verifyProject: resolves and accepts EXPECTED_PROJECT_ID from credential', async () => {
  const mockCred = {
    getProjectId: async () => EXPECTED_PROJECT_ID
  };
  const resolved = await verifyProject(mockCred);
  assert.strictEqual(resolved, EXPECTED_PROJECT_ID);
});

test('verifyProject: resolves and accepts EXPECTED_PROJECT_NUMBER from credential', async () => {
  const mockCred = {
    getProjectId: async () => EXPECTED_PROJECT_NUMBER
  };
  const resolved = await verifyProject(mockCred);
  assert.strictEqual(resolved, EXPECTED_PROJECT_NUMBER);
});

test('verifyProject: falls back to GCLOUD_PROJECT if credential does not provide ID', async () => {
  const origEnv = process.env.GCLOUD_PROJECT;
  try {
    process.env.GCLOUD_PROJECT = EXPECTED_PROJECT_ID;
    const resolved = await verifyProject({});
    assert.strictEqual(resolved, EXPECTED_PROJECT_ID);
  } finally {
    process.env.GCLOUD_PROJECT = origEnv;
  }
});

test('verifyProject: aborts on project mismatch', async () => {
  const mockCred = {
    getProjectId: async () => 'unauthorized-project-123'
  };
  await assert.rejects(
    async () => verifyProject(mockCred),
    /Security Guard Abort: Target project mismatch/
  );
});

test('verifyProject: aborts when project ID is unavailable', async () => {
  const origGcloud = process.env.GCLOUD_PROJECT;
  const origGoogle = process.env.GOOGLE_CLOUD_PROJECT;
  delete process.env.GCLOUD_PROJECT;
  delete process.env.GOOGLE_CLOUD_PROJECT;

  try {
    await assert.rejects(
      async () => verifyProject({}),
      /Security Guard Abort: Could not reliably verify target project ID/
    );
  } finally {
    process.env.GCLOUD_PROJECT = origGcloud;
    process.env.GOOGLE_CLOUD_PROJECT = origGoogle;
  }
});

test('runMigration (DRY-RUN): strictly does NOT call setCustomUserClaims and reports counts', async () => {
  let writeCallCount = 0;
  const mockAuth = {
    listUsers: async () => ({
      users: [
        { uid: 'uid-no-role', customClaims: {} },
        { uid: 'uid-other-role', customClaims: { role: 'viewer', tenant: 'xyz' } },
        { uid: 'uid-already-auth', customClaims: { role: 'authenticated' } }
      ],
      pageToken: undefined
    }),
    setCustomUserClaims: async () => {
      writeCallCount++;
    }
  };

  const logger = createMockLogger();
  const result = await runMigration({
    auth: mockAuth,
    isDryRun: true,
    throttleMs: 0,
    logger
  });

  // Strict invariant: no writes
  assert.strictEqual(writeCallCount, 0, 'setCustomUserClaims must NEVER be called during dry-run');
  assert.strictEqual(result.success, true);
  assert.strictEqual(result.totalScanned, 3);
  assert.strictEqual(result.totalSkipped, 1);
  assert.strictEqual(result.totalWouldMigrate, 2);
  assert.strictEqual(result.totalMigrated, 0);

  // Check that logs clearly state simulation and do not claim completed writes
  const output = logger.logs.join('\n');
  assert.match(output, /DRY RUN/);
  assert.match(output, /Would migrate:\s+2/);
  assert.doesNotMatch(output, /Newly migrated:\s+[1-9]/);
});

test('runMigration (APPLY): sets role: "authenticated" and preserves other custom claims', async () => {
  const writes = [];
  const mockAuth = {
    listUsers: async () => ({
      users: [
        { uid: 'uid-needs-role', customClaims: { tier: 'gold', orgId: 'org_123' } },
        { uid: 'uid-already-auth', customClaims: { role: 'authenticated', tier: 'silver' } }
      ],
      pageToken: undefined
    }),
    setCustomUserClaims: async (uid, claims) => {
      writes.push({ uid, claims });
    }
  };

  const logger = createMockLogger();
  const result = await runMigration({
    auth: mockAuth,
    isDryRun: false,
    throttleMs: 0,
    logger
  });

  assert.strictEqual(result.success, true);
  assert.strictEqual(result.totalScanned, 2);
  assert.strictEqual(result.totalSkipped, 1);
  assert.strictEqual(result.totalMigrated, 1);
  assert.strictEqual(writes.length, 1);

  // Verify preservation of existing claims while injecting role: "authenticated"
  assert.deepStrictEqual(writes[0], {
    uid: 'uid-needs-role',
    claims: {
      tier: 'gold',
      orgId: 'org_123',
      role: 'authenticated'
    }
  });
});

test('runMigration: handles multi-page pagination safely', async () => {
  let callCount = 0;
  const mockAuth = {
    listUsers: async (maxResults, pageToken) => {
      callCount++;
      if (!pageToken) {
        return {
          users: [{ uid: 'uid-page-1', customClaims: {} }],
          pageToken: 'token-page-2'
        };
      } else if (pageToken === 'token-page-2') {
        return {
          users: [{ uid: 'uid-page-2', customClaims: { role: 'authenticated' } }],
          pageToken: undefined
        };
      }
      throw new Error(`Unexpected page token: ${pageToken}`);
    },
    setCustomUserClaims: async () => {}
  };

  const logger = createMockLogger();
  const result = await runMigration({
    auth: mockAuth,
    isDryRun: true,
    throttleMs: 0,
    logger
  });

  assert.strictEqual(callCount, 2, 'Must paginate through both pages');
  assert.strictEqual(result.totalScanned, 2);
  assert.strictEqual(result.totalWouldMigrate, 1);
  assert.strictEqual(result.totalSkipped, 1);
});

test('runMigration (APPLY): records failures without crashing pagination and returns success: false', async () => {
  const mockAuth = {
    listUsers: async () => ({
      users: [
        { uid: 'uid-fail', customClaims: {} },
        { uid: 'uid-success', customClaims: {} }
      ],
      pageToken: undefined
    }),
    setCustomUserClaims: async (uid) => {
      if (uid === 'uid-fail') {
        throw new Error('Firebase write quota exceeded');
      }
    }
  };

  const logger = createMockLogger();
  const result = await runMigration({
    auth: mockAuth,
    isDryRun: false,
    throttleMs: 0,
    logger
  });

  assert.strictEqual(result.success, false);
  assert.strictEqual(result.totalScanned, 2);
  assert.strictEqual(result.totalMigrated, 1);
  assert.deepStrictEqual(result.failedUids, ['uid-fail']);
});
