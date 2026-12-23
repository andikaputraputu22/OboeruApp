-- OboeruApp: In-App Self-Service Account Deletion RPC
-- Run once in Supabase Dashboard -> SQL Editor -> New Query.
-- Idempotent: safe to re-run without affecting existing user data.
--
-- Required for Google Play User Data Policy & Apple App Store Guideline 5.1.1(v).
-- Deleting from auth.users automatically cascades to all user-owned public tables
-- defined with ON DELETE CASCADE in 001_offline_sync_tables.sql:
--   - public.user_deck_blocks
--   - public.user_item_progress
--   - public.user_daily_logs

CREATE OR REPLACE FUNCTION public.delete_own_account()
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth
AS $$
DECLARE
    current_user_id UUID := auth.uid();
BEGIN
    IF current_user_id IS NULL THEN
        RAISE EXCEPTION 'Not authenticated' USING ERRCODE = '42501';
    END IF;

    DELETE FROM auth.users
    WHERE id = current_user_id;
END;
$$;

REVOKE ALL ON FUNCTION public.delete_own_account() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.delete_own_account() TO authenticated;

-- Refresh PostgREST schema cache so the RPC is immediately callable by clients.
NOTIFY pgrst, 'reload schema';
