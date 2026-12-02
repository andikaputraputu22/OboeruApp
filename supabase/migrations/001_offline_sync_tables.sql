-- OboeruApp Offline-First Sync Schema (Supabase PostgreSQL + RLS)
-- Run once in Supabase Dashboard -> SQL Editor -> New Query.
-- Idempotent: safe to re-run without dropping existing user data.

-- 1. user_deck_blocks: user's pinned modular deck blocks on Home
CREATE TABLE IF NOT EXISTS public.user_deck_blocks (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    id TEXT NOT NULL,
    topic TEXT NOT NULL,
    activity_type TEXT NOT NULL,
    daily_target INTEGER NOT NULL DEFAULT 0,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL,
    deleted_at BIGINT,
    PRIMARY KEY (user_id, id)
);

CREATE INDEX IF NOT EXISTS idx_supa_deck_blocks_sync
    ON public.user_deck_blocks(user_id, updated_at);

-- 2. user_item_progress: unified mastery & SRS schedule across all item types (Kana, JLPT N5-N1)
CREATE TABLE IF NOT EXISTS public.user_item_progress (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    item_type TEXT NOT NULL,
    item_id TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'NEW',
    srs_stage INTEGER NOT NULL DEFAULT 0,
    next_review_at BIGINT,
    last_reviewed_at BIGINT,
    correct_count INTEGER NOT NULL DEFAULT 0,
    wrong_count INTEGER NOT NULL DEFAULT 0,
    updated_at BIGINT NOT NULL,
    PRIMARY KEY (user_id, item_type, item_id)
);

CREATE INDEX IF NOT EXISTS idx_supa_item_progress_sync
    ON public.user_item_progress(user_id, updated_at);

-- 3. user_daily_logs: daily practice completions per deck block (used for streaks & statistics)
CREATE TABLE IF NOT EXISTS public.user_daily_logs (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    block_id TEXT NOT NULL,
    log_date TEXT NOT NULL,
    completed_count INTEGER NOT NULL DEFAULT 0,
    updated_at BIGINT NOT NULL,
    PRIMARY KEY (user_id, block_id, log_date)
);

CREATE INDEX IF NOT EXISTS idx_supa_daily_logs_sync
    ON public.user_daily_logs(user_id, updated_at);

-- Enable Row Level Security (RLS) on all user tables
ALTER TABLE public.user_deck_blocks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_item_progress ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_daily_logs ENABLE ROW LEVEL SECURITY;

-- Policies: each authenticated user can only read/write their own rows
DROP POLICY IF EXISTS "Users manage own deck blocks" ON public.user_deck_blocks;
CREATE POLICY "Users manage own deck blocks"
    ON public.user_deck_blocks
    FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users manage own item progress" ON public.user_item_progress;
CREATE POLICY "Users manage own item progress"
    ON public.user_item_progress
    FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users manage own daily logs" ON public.user_daily_logs;
CREATE POLICY "Users manage own daily logs"
    ON public.user_daily_logs
    FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);
