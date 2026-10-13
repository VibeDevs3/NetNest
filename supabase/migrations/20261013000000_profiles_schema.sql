-- ==============================================================================
-- NETNEST SPRINT 1 STEP 3: DATABASE SCHEMA & SECURITY MIGRATION
-- Wrapped in an explicit transaction block to guarantee atomic execution.
-- A preflight failure rolls back the transaction, guaranteeing no subsequent DDL runs.
-- ==============================================================================
BEGIN;

-- ==============================================================================
-- 1. PREFLIGHT SCHEMA VALIDATION & COMPATIBILITY CHECK
-- ==============================================================================
DO $$
DECLARE
    v_id_type TEXT;
    v_id_nullable TEXT;
    v_has_single_pk BOOLEAN;
    v_fk_count INT;
    v_legacy_policy_count INT;
    v_legacy_trigger_count INT;
    v_check_count INT;
    v_col_type TEXT;
    v_col_nullable TEXT;
    v_col_default TEXT;
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.tables 
        WHERE table_schema = 'public' AND table_name = 'profiles'
    ) THEN
        -- 1. Verify id column existence, type (text), and nullability
        SELECT data_type, is_nullable INTO v_id_type, v_id_nullable
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'id';

        IF v_id_type IS NULL THEN
            RAISE EXCEPTION 'Incompatible profiles table: table exists but is missing primary key column "id". If this is an external table, rename or drop it (e.g. ALTER TABLE public.profiles RENAME TO legacy_profiles;) before proceeding.';
        ELSIF v_id_type != 'text' THEN
            RAISE EXCEPTION 'Incompatible profiles table: column "id" is type "%" (expected "text" for Firebase UID). If this is a legacy Supabase starter table (e.g. UUID), rename or drop it before proceeding.', v_id_type;
        ELSIF v_id_nullable = 'YES' THEN
            RAISE EXCEPTION 'Incompatible profiles table: column "id" is nullable. Primary key column must be NOT NULL.';
        END IF;

        -- 2. Verify single-column PRIMARY KEY strictly on "id" alone
        -- (Composite primary keys and UNIQUE-only constraints without a PK on id are strictly rejected)
        SELECT EXISTS (
            SELECT tc.constraint_name
            FROM information_schema.table_constraints tc
            JOIN information_schema.key_column_usage kcu 
              ON tc.constraint_name = kcu.constraint_name 
             AND tc.table_schema = kcu.table_schema
            WHERE tc.table_schema = 'public' 
              AND tc.table_name = 'profiles'
              AND tc.constraint_type = 'PRIMARY KEY'
            GROUP BY tc.constraint_name
            HAVING count(*) = 1 AND max(kcu.column_name) = 'id'
        ) INTO v_has_single_pk;

        IF NOT v_has_single_pk THEN
            RAISE EXCEPTION 'Incompatible profiles table: column "id" lacks a single-column PRIMARY KEY constraint (composite primary keys or UNIQUE-only constraints without a primary key on id are rejected; NetNest architecture strictly requires id to be the single-column PRIMARY KEY). Please inspect or rename the table.';
        END IF;

        -- 3. Verify data types, nullability, and defaults of all other columns if present
        -- email: must be text and nullable
        SELECT data_type, is_nullable INTO v_col_type, v_col_nullable
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'email';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'text' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "email" has type "%" (expected "text").', v_col_type;
            ELSIF v_col_nullable = 'NO' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "email" has NOT NULL constraint. NetNest domain allows nullable email for arbitrary auth providers.';
            END IF;
        END IF;

        -- display_name: must be text and nullable
        SELECT data_type, is_nullable INTO v_col_type, v_col_nullable
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'display_name';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'text' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "display_name" has type "%" (expected "text").', v_col_type;
            ELSIF v_col_nullable = 'NO' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "display_name" has NOT NULL constraint.';
            END IF;
        END IF;

        -- avatar_url: must be text and nullable
        SELECT data_type, is_nullable INTO v_col_type, v_col_nullable
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'avatar_url';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'text' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "avatar_url" has type "%" (expected "text").', v_col_type;
            ELSIF v_col_nullable = 'NO' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "avatar_url" has NOT NULL constraint.';
            END IF;
        END IF;

        -- provider: must be text, NOT NULL, and default 'password'
        SELECT data_type, is_nullable, column_default INTO v_col_type, v_col_nullable, v_col_default
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'provider';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'text' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "provider" has type "%" (expected "text").', v_col_type;
            ELSIF v_col_nullable = 'YES' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "provider" is nullable. Must be NOT NULL with default "password".';
            ELSIF v_col_default IS NULL OR TRIM(v_col_default) NOT IN ('''password''::text', '''password''') THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "provider" has default "%" (expected default ''password''::text).', COALESCE(v_col_default, 'NULL');
            END IF;
        END IF;

        -- created_at: must be timestamptz, NOT NULL, and default now()
        SELECT data_type, is_nullable, column_default INTO v_col_type, v_col_nullable, v_col_default
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'created_at';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'timestamp with time zone' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "created_at" has type "%" (expected "timestamp with time zone").', v_col_type;
            ELSIF v_col_nullable = 'YES' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "created_at" is nullable. Must be NOT NULL with default now().';
            ELSIF v_col_default IS NULL OR TRIM(v_col_default) NOT IN ('now()', 'CURRENT_TIMESTAMP', 'current_timestamp') THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "created_at" has default "%" (expected default now()).', COALESCE(v_col_default, 'NULL');
            END IF;
        END IF;

        -- updated_at: must be timestamptz, NOT NULL, and default now()
        SELECT data_type, is_nullable, column_default INTO v_col_type, v_col_nullable, v_col_default
        FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'profiles' AND column_name = 'updated_at';
        IF v_col_type IS NOT NULL THEN
            IF v_col_type != 'timestamp with time zone' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "updated_at" has type "%" (expected "timestamp with time zone").', v_col_type;
            ELSIF v_col_nullable = 'YES' THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "updated_at" is nullable. Must be NOT NULL with default now().';
            ELSIF v_col_default IS NULL OR TRIM(v_col_default) NOT IN ('now()', 'CURRENT_TIMESTAMP', 'current_timestamp') THEN
                RAISE EXCEPTION 'Incompatible profiles table: column "updated_at" has default "%" (expected default now()).', COALESCE(v_col_default, 'NULL');
            END IF;
        END IF;

        -- 4. Check for incompatible foreign key constraints
        SELECT count(*) INTO v_fk_count
        FROM information_schema.table_constraints tc
        WHERE tc.table_schema = 'public' AND tc.table_name = 'profiles'
          AND tc.constraint_type = 'FOREIGN KEY';

        IF v_fk_count > 0 THEN
            RAISE EXCEPTION 'Incompatible foreign key constraint(s) detected on public.profiles (% found). NetNest profiles table operates without relational foreign keys (id is a standalone Firebase Auth UID). Drop or rename the legacy table before proceeding.', v_fk_count;
        END IF;

        -- 5. Check for unmanaged/legacy RLS policies
        SELECT count(*) INTO v_legacy_policy_count
        FROM pg_policies
        WHERE schemaname = 'public' AND tablename = 'profiles'
          AND policyname NOT IN (
            'Users can read own profile',
            'Users can insert own profile',
            'Users can update own profile'
          );

        IF v_legacy_policy_count > 0 THEN
            RAISE EXCEPTION 'Unmanaged or legacy RLS policies detected on public.profiles (% unmanaged policy(ies)). Existing policies could conflict with or weaken NetNest security. Please drop or rename the legacy table before proceeding.', v_legacy_policy_count;
        END IF;

        -- 6. Check for unmanaged/legacy triggers
        SELECT count(*) INTO v_legacy_trigger_count
        FROM information_schema.triggers
        WHERE event_object_schema = 'public' AND event_object_table = 'profiles'
          AND trigger_name != 'handle_profile_mutation_trigger';

        IF v_legacy_trigger_count > 0 THEN
            RAISE EXCEPTION 'Unmanaged or legacy trigger(s) detected on public.profiles (% found). Unmanaged triggers can interfere with profile mutations or reference external auth tables. Drop or rename the legacy table before proceeding.', v_legacy_trigger_count;
        END IF;

        -- 7. Check for unmanaged CHECK constraints
        SELECT count(*) INTO v_check_count
        FROM information_schema.table_constraints tc
        WHERE tc.table_schema = 'public' AND tc.table_name = 'profiles'
          AND tc.constraint_type = 'CHECK'
          AND tc.constraint_name NOT LIKE '%_not_null';

        IF v_check_count > 0 THEN
            RAISE EXCEPTION 'Unmanaged CHECK constraint(s) detected on public.profiles (% found). Existing check constraints could reject valid NetNest profile values. Drop or rename the legacy table before proceeding.', v_check_count;
        END IF;
    END IF;
END $$;

-- ==============================================================================
-- 2. Table Creation & Schema Evolution (Idempotent Safe)
-- ==============================================================================
CREATE TABLE IF NOT EXISTS public.profiles (
    id TEXT PRIMARY KEY,
    email TEXT,
    display_name TEXT,
    avatar_url TEXT,
    provider TEXT NOT NULL DEFAULT 'password',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS email TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS display_name TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS avatar_url TEXT;
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS provider TEXT NOT NULL DEFAULT 'password';
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE INDEX IF NOT EXISTS idx_profiles_email ON public.profiles(email);

-- ==============================================================================
-- 3. Least-Privilege Role Grants
-- ==============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.profiles FORCE ROW LEVEL SECURITY;

REVOKE ALL ON public.profiles FROM public;
REVOKE ALL ON public.profiles FROM anon;
GRANT SELECT, INSERT, UPDATE ON public.profiles TO authenticated;

-- ==============================================================================
-- 4. Comprehensive Mutation Trigger (SECURITY INVOKER)
-- ==============================================================================
CREATE OR REPLACE FUNCTION public.handle_profile_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY INVOKER
AS $$
DECLARE
    jwt_sub TEXT;
    jwt_provider TEXT;
BEGIN
    jwt_sub := auth.jwt()->>'sub';
    jwt_provider := auth.jwt()->'firebase'->>'sign_in_provider';

    IF TG_OP = 'INSERT' THEN
        -- Enforce primary key matches authenticated JWT subject
        NEW.id := jwt_sub;

        -- Derive provider strictly and exclusively from verified JWT claims
        IF jwt_provider = 'google.com' THEN
            NEW.provider := 'google';
        ELSIF jwt_provider = 'password' THEN
            NEW.provider := 'password';
        ELSE
            RAISE EXCEPTION 'Unsupported or missing authentication provider claim: %', COALESCE(jwt_provider, 'NULL')
                USING ERRCODE = '22023'; -- invalid_parameter_value
        END IF;

        -- Enforce server UTC timestamps on creation
        NEW.created_at := now();
        NEW.updated_at := now();

    ELSIF TG_OP = 'UPDATE' THEN
        -- Enforce immutability of system-managed fields
        NEW.id := OLD.id;
        NEW.provider := OLD.provider;
        NEW.created_at := OLD.created_at;
        NEW.updated_at := now();

        -- Non-destructive null merging
        IF NEW.display_name IS NULL THEN
            NEW.display_name := OLD.display_name;
        END IF;
        IF NEW.avatar_url IS NULL THEN
            NEW.avatar_url := OLD.avatar_url;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS handle_profile_mutation_trigger ON public.profiles;
CREATE TRIGGER handle_profile_mutation_trigger
    BEFORE INSERT OR UPDATE ON public.profiles
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_profile_mutation();

-- ==============================================================================
-- 5. Row Level Security Policies (Idempotent Safe)
-- ==============================================================================
DROP POLICY IF EXISTS "Users can read own profile" ON public.profiles;
CREATE POLICY "Users can read own profile"
    ON public.profiles
    FOR SELECT
    TO authenticated
    USING (
        (auth.jwt()->>'sub' = id)
    );

DROP POLICY IF EXISTS "Users can insert own profile" ON public.profiles;
CREATE POLICY "Users can insert own profile"
    ON public.profiles
    FOR INSERT
    TO authenticated
    WITH CHECK (
        (auth.jwt()->>'sub' = id)
    );

DROP POLICY IF EXISTS "Users can update own profile" ON public.profiles;
CREATE POLICY "Users can update own profile"
    ON public.profiles
    FOR UPDATE
    TO authenticated
    USING (
        (auth.jwt()->>'sub' = id)
    )
    WITH CHECK (
        (auth.jwt()->>'sub' = id)
    );

COMMIT;
