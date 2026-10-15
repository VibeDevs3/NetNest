-- ==============================================================================
-- NETNEST SPRINT 1: SUPABASE STORAGE AVATAR BUCKET & RLS POLICIES
-- ==============================================================================
-- Architecture & Privacy Decision:
-- 1. Public Bucket: The 'avatars' bucket is configured with public = true so that
--    profile pictures can be downloaded directly and rendered by clients via
--    the public CDN endpoint: /storage/v1/object/public/avatars/{userId}/avatar.webp
--    without requiring custom dynamic Bearer token injection during image loads.
-- 2. Public Download Notice: Direct HTTP GET requests to the public endpoint
--    bypass storage.objects RLS by design for public asset delivery.
-- 3. Strict Mutation Isolation: Upload (INSERT), Overwrite (UPDATE), and Deletion
--    (DELETE) policies strictly enforce that an authenticated user can only modify
--    objects matching their own Firebase UID: 'avatars/{firebase_uid}/*'.
-- 4. User-Isolated SELECT: Queries on storage.objects (such as PostgREST table
--    queries or internal upsert conflict checks) are restricted to the owner's
--    own folder, preventing authenticated users from enumerating other users' files.
-- 5. JWT Integration: Supabase extracts the subject claim via auth.jwt()->>'sub',
--    which matches the authenticated Firebase UID.
-- 6. Constraints: File size limit of 150 KB (153600 bytes) and image/webp MIME restriction.
-- 7. Deployment Notice: This script is idempotent. To apply to the remote Supabase
--    project (e.g. uzpuznfycivdpwvoozfc), run this script in the Supabase SQL Editor.
-- ==============================================================================

BEGIN;

-- 1. Ensure the 'avatars' bucket exists with public access and strict limits
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'avatars',
    'avatars',
    true, -- Public bucket: allows direct public downloads via /storage/v1/object/public/avatars/{userId}/avatar.webp
    153600, -- Hard limit: 150 KB (150 * 1024 bytes)
    ARRAY['image/webp'] -- Strict MIME type enforcement
)
ON CONFLICT (id) DO UPDATE SET
    public = true,
    file_size_limit = 153600,
    allowed_mime_types = ARRAY['image/webp'];

-- 2. Idempotent Policy Definitions on storage.objects
-- Note: Row Level Security is already enabled on storage.objects by Supabase Storage by default.
-- Table ownership belongs to supabase_storage_admin, so ALTER TABLE must not be executed directly.

-- Policy A: INSERT (Upload own avatar only)
DROP POLICY IF EXISTS "Users can upload their own avatar" ON storage.objects;
CREATE POLICY "Users can upload their own avatar"
ON storage.objects FOR INSERT
TO authenticated
WITH CHECK (
    bucket_id = 'avatars'
    AND (storage.foldername(name))[1] = (auth.jwt()->>'sub')
);

-- Policy B: UPDATE (Replace/upsert own avatar only)
DROP POLICY IF EXISTS "Users can update their own avatar" ON storage.objects;
CREATE POLICY "Users can update their own avatar"
ON storage.objects FOR UPDATE
TO authenticated
USING (
    bucket_id = 'avatars'
    AND (storage.foldername(name))[1] = (auth.jwt()->>'sub')
)
WITH CHECK (
    bucket_id = 'avatars'
    AND (storage.foldername(name))[1] = (auth.jwt()->>'sub')
);

-- Policy C: DELETE (Remove own avatar only)
DROP POLICY IF EXISTS "Users can delete their own avatar" ON storage.objects;
CREATE POLICY "Users can delete their own avatar"
ON storage.objects FOR DELETE
TO authenticated
USING (
    bucket_id = 'avatars'
    AND (storage.foldername(name))[1] = (auth.jwt()->>'sub')
);

-- Policy D: SELECT (Owner-isolated SELECT on storage.objects)
-- Notice: Since the bucket is public (public = true), direct asset retrieval via
-- /storage/v1/object/public/... bypasses RLS by design for public CDN delivery.
-- This SELECT policy governs PostgREST / table-level queries and internal upsert
-- existence checks on storage.objects, restricting them to the authenticated user's own folder.
DROP POLICY IF EXISTS "Authenticated users can read avatars" ON storage.objects;
DROP POLICY IF EXISTS "Users can read own avatar" ON storage.objects;
DROP POLICY IF EXISTS "Users can view own avatar" ON storage.objects;
CREATE POLICY "Users can read own avatar"
ON storage.objects FOR SELECT
TO authenticated
USING (
    bucket_id = 'avatars'
    AND (storage.foldername(name))[1] = (auth.jwt()->>'sub')
);

COMMIT;
