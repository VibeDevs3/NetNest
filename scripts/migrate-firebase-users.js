/**
 * NetNest Firebase User Custom Claims Backfill Script
 * 
 * Injects `role: "authenticated"` into customClaims for existing Firebase users.
 * Preserves existing user claims, throttles writes to avoid quota issues,
 * enforces strict project guards, and defaults to safe dry-run mode.
 * 
 * Usage:
 *   # Dry-run mode (Default, safe, zero writes):
 *   node scripts/migrate-firebase-users.js
 *   node scripts/migrate-firebase-users.js --dry-run
 * 
 *   # Live apply mode (Explicit flag required):
 *   node scripts/migrate-firebase-users.js --apply
 */

const path = require('path');

const EXPECTED_PROJECT_ID = 'netnest-dns';
const EXPECTED_PROJECT_NUMBER = '716828785207';
const ALLOWED_PROJECT_IDENTIFIERS = new Set([EXPECTED_PROJECT_ID, EXPECTED_PROJECT_NUMBER]);

/**
 * Resolves firebase-admin from local functions/node_modules if not in root.
 */
function getFirebaseAdmin() {
  try {
    return require('firebase-admin');
  } catch {
    const functionsNodeModules = path.resolve(__dirname, '..', 'functions', 'node_modules');
    module.paths.push(functionsNodeModules);
    return require('firebase-admin');
  }
}

/**
 * Parses CLI arguments.
 * - Defaults to dry-run mode.
 * - Live write requires explicit --apply.
 * - Rejects conflicting or unknown flags.
 */
function parseArgs(args = process.argv.slice(2)) {
  let isDryRun = true;
  let isApply = false;
  const unknownArgs = [];

  for (const arg of args) {
    if (arg === '--dry-run') {
      isDryRun = true;
    } else if (arg === '--apply') {
      isApply = true;
    } else if (arg === '--help' || arg === '-h') {
      return { showHelp: true };
    } else {
      unknownArgs.push(arg);
    }
  }

  if (unknownArgs.length > 0) {
    throw new Error(`Unknown argument(s): ${unknownArgs.join(', ')}. Supported flags: --dry-run, --apply, --help`);
  }

  if (args.includes('--dry-run') && isApply) {
    throw new Error('Conflicting flags: cannot specify both --dry-run and --apply simultaneously.');
  }

  if (isApply) {
    isDryRun = false;
  }

  return { isDryRun, isApply };
}

/**
 * Strict project guard.
 * Verifies that the resolved project matches netnest-dns (or 716828785207).
 * Aborts on mismatch or uncertainty.
 */
async function verifyProject(credential) {
  let resolvedProjectId = null;

  if (credential && typeof credential.getProjectId === 'function') {
    try {
      resolvedProjectId = await credential.getProjectId();
    } catch {
      // Ignore resolution failure and fall back to environment variables
    }
  }

  if (!resolvedProjectId) {
    resolvedProjectId = process.env.GCLOUD_PROJECT || process.env.GOOGLE_CLOUD_PROJECT;
  }

  if (!resolvedProjectId || typeof resolvedProjectId !== 'string') {
    throw new Error(
      `Security Guard Abort: Could not reliably verify target project ID from credentials or environment. Refusing to execute without explicit confirmation of "${EXPECTED_PROJECT_ID}".`
    );
  }

  const trimmed = resolvedProjectId.trim();
  if (!ALLOWED_PROJECT_IDENTIFIERS.has(trimmed)) {
    throw new Error(
      `Security Guard Abort: Target project mismatch. Expected "${EXPECTED_PROJECT_ID}" ("${EXPECTED_PROJECT_NUMBER}"), but resolved "${trimmed}". Execution halted to protect external environments.`
    );
  }

  return trimmed;
}

/**
 * Executes the user migration or dry-run simulation.
 * 
 * In dry-run mode:
 * - setCustomUserClaims is NEVER called under any circumstance.
 * - Reports how many users would change, how many are already valid, and total scanned.
 * - Does not label simulated changes as completed migrations.
 * 
 * In apply mode:
 * - Preserves existing custom claims while injecting role: "authenticated".
 * - Skips accounts already possessing role: "authenticated".
 * - Throttles mutations to respect write quotas.
 */
async function runMigration({ auth, isDryRun = true, throttleMs = 50, logger = console }) {
  const modeLabel = isDryRun ? 'DRY RUN (Simulation - Zero writes)' : 'LIVE APPLY (Mutations enabled)';
  logger.log(`\n==================================================`);
  logger.log(`NetNest Firebase Custom Claims Migration`);
  logger.log(`Mode: ${modeLabel}`);
  logger.log(`Target Role: role = "authenticated"`);
  logger.log(`==================================================\n`);

  let nextPageToken;
  let totalScanned = 0;
  let totalSkipped = 0;
  let totalWouldMigrate = 0;
  let totalMigrated = 0;
  const failedUids = [];

  do {
    const listUsersResult = await auth.listUsers(1000, nextPageToken);
    for (const user of listUsersResult.users) {
      totalScanned++;
      const currentClaims = user.customClaims || {};

      if (currentClaims.role === 'authenticated') {
        totalSkipped++;
        continue;
      }

      if (isDryRun) {
        // STRICT INVARIANT: Never call setCustomUserClaims during dry-run
        totalWouldMigrate++;
        logger.log(`[DRY-RUN] User UID: ${user.uid} would receive role: 'authenticated'`);
      } else {
        try {
          await auth.setCustomUserClaims(user.uid, {
            ...currentClaims,
            role: 'authenticated'
          });
          totalMigrated++;
          logger.log(`[APPLY] Migrated user UID: ${user.uid}`);
          if (throttleMs > 0) {
            await new Promise((resolve) => setTimeout(resolve, throttleMs));
          }
        } catch (err) {
          logger.error(`Failed to set claim for UID ${user.uid}:`, err && err.message ? err.message : err);
          failedUids.push(user.uid);
        }
      }
    }
    nextPageToken = listUsersResult.pageToken;
  } while (nextPageToken);

  logger.log('\n--- Migration Summary ---');
  logger.log(`Execution Mode:  ${modeLabel}`);
  logger.log(`Total scanned:   ${totalScanned}`);
  logger.log(`Already valid:   ${totalSkipped}`);
  if (isDryRun) {
    logger.log(`Would migrate:   ${totalWouldMigrate} (simulated; 0 writes performed)`);
  } else {
    logger.log(`Newly migrated:  ${totalMigrated}`);
  }
  logger.log(`Failures:        ${failedUids.length}`);

  if (failedUids.length > 0) {
    logger.error('Failed UIDs (retry needed):', JSON.stringify(failedUids));
    return {
      success: false,
      totalScanned,
      totalSkipped,
      totalWouldMigrate,
      totalMigrated,
      failedUids
    };
  }

  logger.log(isDryRun ? 'Dry-run completed successfully.' : 'Migration completed successfully.');
  return {
    success: true,
    totalScanned,
    totalSkipped,
    totalWouldMigrate,
    totalMigrated,
    failedUids: []
  };
}

async function main() {
  let parsed;
  try {
    parsed = parseArgs(process.argv.slice(2));
  } catch (err) {
    console.error(`Error: ${err.message}`);
    process.exit(1);
  }

  if (parsed.showHelp) {
    console.log(`
Usage: node scripts/migrate-firebase-users.js [flags]

Flags:
  --dry-run   (Default) Inspect accounts and simulate migration without writing any custom claims.
  --apply     Explicitly execute live mutations to inject role: "authenticated".
  --help, -h  Show this help message.
`);
    process.exit(0);
  }

  const admin = getFirebaseAdmin();
  const credential = admin.credential.applicationDefault();

  console.log(`Verifying target Firebase project...`);
  const verifiedProject = await verifyProject(credential);
  console.log(`Verified project guard: ${verifiedProject} matches NetNest authorization.`);

  if (admin.apps.length === 0) {
    admin.initializeApp({
      credential,
      projectId: EXPECTED_PROJECT_ID
    });
  }

  const result = await runMigration({
    auth: admin.auth(),
    isDryRun: parsed.isDryRun,
    throttleMs: parsed.isDryRun ? 0 : 50
  });

  if (!result.success) {
    process.exit(1);
  }
  process.exit(0);
}

if (require.main === module) {
  main().catch((err) => {
    console.error('Fatal migration error:', err);
    process.exit(1);
  });
}

module.exports = {
  EXPECTED_PROJECT_ID,
  EXPECTED_PROJECT_NUMBER,
  parseArgs,
  verifyProject,
  runMigration
};
