-- =====================================================================
-- Pegasus Voice Assistant — Initial Schema (v1)
-- Written to be SQLite-compatible by default; MySQL-specific notes are
-- called out where types diverge (see comments). Applied via
-- src/pegasus/database/migrations/0001_initial.py in Phase 2.
-- =====================================================================

-- ---------------------------------------------------------------------
-- users: one row per authorized human. Pegasus is single-owner by
-- default but the schema supports multiple authorized users (e.g.
-- family members with different permission levels).
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    display_name        TEXT NOT NULL,
    role                TEXT NOT NULL DEFAULT 'owner',      -- owner | admin | limited
    password_hash       TEXT NOT NULL,                       -- bcrypt hash only, never plaintext
    preferred_language  TEXT NOT NULL DEFAULT 'en',
    is_active           INTEGER NOT NULL DEFAULT 1,          -- boolean: 0/1
    created_at          TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- voice_profiles: enrolled voiceprint embeddings for voice auth.
-- embedding stored as BLOB (serialized vector); never raw audio.
-- ---------------------------------------------------------------------
CREATE TABLE voice_profiles (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    embedding       BLOB NOT NULL,
    model_version   TEXT NOT NULL,                           -- which embedding model produced this
    enrolled_at     TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- face_profiles: enrolled facial embeddings for face auth.
-- Same rule: embeddings only, never raw images, stored encrypted at rest.
-- ---------------------------------------------------------------------
CREATE TABLE face_profiles (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    embedding       BLOB NOT NULL,
    model_version   TEXT NOT NULL,
    enrolled_at     TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- sessions: active/expired authenticated sessions, for timeout and
-- audit purposes.
-- ---------------------------------------------------------------------
CREATE TABLE sessions (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    auth_method     TEXT NOT NULL,                           -- voice | face | password | multi_factor
    started_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at      TEXT NOT NULL,
    ended_at        TEXT
);

-- ---------------------------------------------------------------------
-- conversations / messages: chat history, scoped per user.
-- ---------------------------------------------------------------------
CREATE TABLE conversations (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           TEXT,
    started_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_active_at  TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE messages (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    conversation_id     INTEGER NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    role                TEXT NOT NULL,                       -- user | assistant | system
    content             TEXT NOT NULL,
    ai_source           TEXT,                                 -- offline:<model> | online:<provider>/<model>
    created_at          TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- memory_facts: long-term, user-approved memory (name, preferences,
-- projects, etc). Every fact tracks consent and is encrypted at the
-- application layer before being written to `value_encrypted`.
-- ---------------------------------------------------------------------
CREATE TABLE memory_facts (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id             INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category            TEXT NOT NULL,                       -- identity | education | career | preference | ...
    key                 TEXT NOT NULL,
    value_encrypted     BLOB NOT NULL,
    user_approved       INTEGER NOT NULL DEFAULT 0,           -- boolean: explicit opt-in required
    created_at          TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, category, key)
);

-- ---------------------------------------------------------------------
-- commands_log: every executed voice/text command, for audit and for
-- the "learn frequently used commands" personalization feature.
-- ---------------------------------------------------------------------
CREATE TABLE commands_log (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id             INTEGER REFERENCES users(id) ON DELETE SET NULL,
    command_name        TEXT NOT NULL,
    parameters_json      TEXT,
    required_confirmation INTEGER NOT NULL DEFAULT 0,
    confirmed           INTEGER,                             -- NULL = n/a, 0 = denied, 1 = confirmed
    status              TEXT NOT NULL,                        -- success | failed | denied
    executed_at         TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- security_audit_log: authentication attempts, lockouts, permission
-- denials — separate from commands_log for focused security review.
-- ---------------------------------------------------------------------
CREATE TABLE security_audit_log (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER REFERENCES users(id) ON DELETE SET NULL,
    event_type      TEXT NOT NULL,                            -- auth_success | auth_failure | lockout | permission_denied
    detail          TEXT,
    ip_or_source    TEXT,
    created_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- plugins: registry of installed plugins and their declared permissions.
-- ---------------------------------------------------------------------
CREATE TABLE plugins (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    name                TEXT NOT NULL UNIQUE,
    version             TEXT NOT NULL,
    entry_point         TEXT NOT NULL,
    permissions_json     TEXT NOT NULL,                       -- declared manifest permissions
    enabled             INTEGER NOT NULL DEFAULT 1,
    installed_at        TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- reminders / scheduled_tasks: automation subsystem.
-- ---------------------------------------------------------------------
CREATE TABLE scheduled_tasks (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    task_type       TEXT NOT NULL,                            -- reminder | routine | backup | maintenance
    payload_json    TEXT NOT NULL,
    cron_expression TEXT,                                     -- for recurring tasks
    run_at          TEXT,                                     -- for one-off tasks
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- file_index: lightweight local index for fast natural-language file
-- search ("find yesterday's PDF"). Rebuilt/updated by a watchdog process.
-- ---------------------------------------------------------------------
CREATE TABLE file_index (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    path            TEXT NOT NULL UNIQUE,
    file_type       TEXT,
    size_bytes      INTEGER,
    modified_at     TEXT,
    summary         TEXT,                                     -- AI-generated summary, populated lazily
    indexed_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------------------
-- settings: key-value store for user-adjustable runtime settings that
-- aren't part of the static config.yaml (e.g. UI preferences).
-- ---------------------------------------------------------------------
CREATE TABLE settings (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER REFERENCES users(id) ON DELETE CASCADE,
    key             TEXT NOT NULL,
    value_json      TEXT NOT NULL,
    updated_at      TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(user_id, key)
);

-- ---------------------------------------------------------------------
-- Indexes for the query patterns Phase 2+ services will run most often.
-- ---------------------------------------------------------------------
CREATE INDEX idx_messages_conversation ON messages(conversation_id, created_at);
CREATE INDEX idx_commands_log_user_time ON commands_log(user_id, executed_at);
CREATE INDEX idx_security_audit_user_time ON security_audit_log(user_id, created_at);
CREATE INDEX idx_memory_facts_user_category ON memory_facts(user_id, category);
CREATE INDEX idx_file_index_path ON file_index(path);
