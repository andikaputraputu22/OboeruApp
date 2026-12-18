-- OboeruApp: Study Block Customization (custom title & custom icon)
-- Run once in Supabase Dashboard -> SQL Editor -> New Query.
-- Idempotent: safe to re-run without affecting existing user data.

ALTER TABLE public.user_deck_blocks
    ADD COLUMN IF NOT EXISTS custom_title TEXT;

ALTER TABLE public.user_deck_blocks
    ADD COLUMN IF NOT EXISTS custom_icon TEXT;

-- Refresh PostgREST schema cache so the new columns are immediately visible to clients.
NOTIFY pgrst, 'reload schema';
