-- Sunrise Remix PostgreSQL schema
-- Apply to your PostgreSQL server, then expose it with PostgREST or Supabase.
-- The app syncs to:  <REST base URL>/sunrise_events
--
--   psql "$DATABASE_URL" -f postgres/schema.sql

CREATE TABLE IF NOT EXISTS sunrise_events (
    id                     TEXT PRIMARY KEY,
    owner_account          TEXT        NOT NULL,
    title                  TEXT        NOT NULL,
    description            TEXT        NOT NULL DEFAULT '',
    date_iso               DATE        NOT NULL,
    start_time             TIME        NOT NULL,
    end_time               TIME        NOT NULL,
    is_all_day             BOOLEAN     NOT NULL DEFAULT FALSE,
    location               TEXT        NOT NULL DEFAULT '',
    platform               TEXT        NOT NULL,
    color                  TEXT        NOT NULL,
    recurrence             TEXT        NOT NULL DEFAULT 'NONE',
    rsvp_status            TEXT        NOT NULL DEFAULT 'GOING',
    social_handle          TEXT        NOT NULL DEFAULT '',
    meeting_url            TEXT        NOT NULL DEFAULT '',
    attendees              JSONB       NOT NULL DEFAULT '[]'::jsonb,
    tags                   JSONB       NOT NULL DEFAULT '[]'::jsonb,
    custom_user_notes      TEXT        NOT NULL DEFAULT '',
    is_modified_by_user    BOOLEAN     NOT NULL DEFAULT FALSE,
    is_completed           BOOLEAN     NOT NULL DEFAULT FALSE,
    reminder_minutes       INTEGER     NOT NULL DEFAULT 15,
    entry_type             TEXT        NOT NULL DEFAULT 'EVENT',
    series_interval        INTEGER     NOT NULL DEFAULT 1,
    series_days_of_week    JSONB       NOT NULL DEFAULT '[]'::jsonb,
    series_end_condition   TEXT        NOT NULL DEFAULT 'NEVER',
    series_end_date_iso    TEXT        NOT NULL DEFAULT '',
    series_max_occurrences INTEGER     NOT NULL DEFAULT 12,
    visibility             TEXT        NOT NULL DEFAULT 'DEFAULT',
    availability           TEXT        NOT NULL DEFAULT 'BUSY',
    task_priority          TEXT        NOT NULL DEFAULT 'NORMAL',
    google_task_list       TEXT        NOT NULL DEFAULT 'My Tasks',
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sunrise_events_owner_date ON sunrise_events (owner_account, date_iso);
CREATE INDEX IF NOT EXISTS idx_sunrise_events_tags ON sunrise_events USING GIN (tags);

CREATE OR REPLACE FUNCTION sunrise_touch_updated_at() RETURNS trigger AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_sunrise_events_updated_at ON sunrise_events;
CREATE TRIGGER trg_sunrise_events_updated_at
    BEFORE UPDATE ON sunrise_events
    FOR EACH ROW EXECUTE FUNCTION sunrise_touch_updated_at();

-- IMPORTANT (Supabase / PostgREST): enable Row Level Security and add a policy that limits each
-- authenticated user to rows where owner_account matches their identity before going to production.
