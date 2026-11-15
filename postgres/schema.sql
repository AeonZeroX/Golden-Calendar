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
    ical_uid               TEXT        NOT NULL DEFAULT '',
    time_zone_id           TEXT        NOT NULL DEFAULT 'America/Los_Angeles',
    drive_attachments      JSONB       NOT NULL DEFAULT '[]'::jsonb,
    recurring_event_id     TEXT        NOT NULL DEFAULT '',
    original_date_iso      TEXT        NOT NULL DEFAULT '',
    exdates                JSONB       NOT NULL DEFAULT '[]'::jsonb,
    sequence               INTEGER     NOT NULL DEFAULT 0,
    etag                   TEXT        NOT NULL DEFAULT '',
    sync_seq               BIGINT      NOT NULL DEFAULT 0,
    deleted_at_epoch_ms    BIGINT      NOT NULL DEFAULT 0,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sunrise_events_owner_date ON sunrise_events (owner_account, date_iso);
CREATE INDEX IF NOT EXISTS idx_sunrise_events_tags ON sunrise_events USING GIN (tags);
CREATE INDEX IF NOT EXISTS idx_sunrise_events_recurring_parent ON sunrise_events (recurring_event_id, original_date_iso);
CREATE INDEX IF NOT EXISTS idx_sunrise_events_sync_seq ON sunrise_events (owner_account, sync_seq);

CREATE TABLE IF NOT EXISTS sunrise_calendar_acls (
    calendar_id            TEXT        NOT NULL DEFAULT 'primary',
    owner_account          TEXT        NOT NULL,
    grantee_email          TEXT        NOT NULL,
    role                   TEXT        NOT NULL DEFAULT 'READER'
                           CHECK (role IN ('FREE_BUSY_READER', 'READER', 'WRITER', 'OWNER')),
    updated_at_epoch_ms    BIGINT      NOT NULL DEFAULT 0,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (calendar_id, grantee_email)
);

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

CREATE TABLE IF NOT EXISTS sunrise_social_auth_sessions (
    provider               TEXT PRIMARY KEY,
    owner_account          TEXT        NOT NULL,
    platform               TEXT        NOT NULL,
    account_handle         TEXT        NOT NULL,
    email                  TEXT        NOT NULL,
    display_name           TEXT        NOT NULL,
    scopes                 JSONB       NOT NULL DEFAULT '[]'::jsonb,
    is_connected           BOOLEAN     NOT NULL DEFAULT TRUE,
    auth_mode_label        TEXT        NOT NULL DEFAULT 'OAuth2 PKCE / Social Session',
    synced_events_count    INTEGER     NOT NULL DEFAULT 0,
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS sunrise_google_calendar_sync_journal (
    sync_id                 TEXT PRIMARY KEY,
    owner_account           TEXT        NOT NULL,
    operation               TEXT        NOT NULL,
    event_id                TEXT        NOT NULL,
    event_title             TEXT        NOT NULL,
    google_calendar_account TEXT        NOT NULL,
    sync_channel            TEXT        NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sunrise_google_sync_owner_time
    ON sunrise_google_calendar_sync_journal (owner_account, created_at DESC);

-- IMPORTANT (Supabase / PostgREST): enable Row Level Security and add a policy that limits each
-- authenticated user to rows where owner_account matches their identity before going to production.
