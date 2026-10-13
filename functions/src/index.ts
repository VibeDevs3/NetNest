import { beforeUserCreated, beforeUserSignedIn } from "firebase-functions/v2/identity";

/**
 * Injects role: "authenticated" into Firebase ID tokens before token issuance on account creation.
 * Enables Supabase PostgREST to recognize the token under the 'authenticated' PostgreSQL role.
 */
export const injectSupabaseRoleOnCreate = beforeUserCreated((event) => {
  return {
    customClaims: {
      role: "authenticated"
    }
  };
});

/**
 * Injects role: "authenticated" into Firebase ID tokens before token issuance on sign-in.
 * Enables returning users and OAuth logins to receive the required Supabase role claim.
 */
export const injectSupabaseRoleOnSignIn = beforeUserSignedIn((event) => {
  return {
    customClaims: {
      role: "authenticated"
    }
  };
});
