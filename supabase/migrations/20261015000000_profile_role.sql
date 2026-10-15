-- ==============================================================================
-- NETNEST SPRINT 2 INCREMENT 2.1: PROFILE ROLE SCHEMA MIGRATION
-- Wrapped in an explicit transaction block to guarantee atomic execution.
-- Adds optional 'role' column to public.profiles and updates handle_profile_mutation().
-- ==============================================================================
BEGIN;

-- 1. Add role column idempotently
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS role TEXT;

-- 2. Update comprehensive mutation trigger to support non-destructive role merging on UPDATE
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
        IF NEW.role IS NULL THEN
            NEW.role := OLD.role;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

COMMIT;
