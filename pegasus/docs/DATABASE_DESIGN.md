# Pegasus Voice Assistant — Database Design (Phase 1)

Schema source of truth: `database/schema.sql` (validated against SQLite
in Phase 1 — see build log). Migrations will formalize this in Alembic
starting Phase 2, using this file as v1.

## Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ VOICE_PROFILES : has
    USERS ||--o{ FACE_PROFILES : has
    USERS ||--o{ SESSIONS : has
    USERS ||--o{ CONVERSATIONS : has
    USERS ||--o{ MEMORY_FACTS : has
    USERS ||--o{ COMMANDS_LOG : issues
    USERS ||--o{ SECURITY_AUDIT_LOG : "generates events for"
    USERS ||--o{ SCHEDULED_TASKS : owns
    USERS ||--o{ SETTINGS : configures
    CONVERSATIONS ||--o{ MESSAGES : contains

    USERS {
        int id PK
        string display_name
        string role
        string password_hash
        string preferred_language
        bool is_active
    }
    VOICE_PROFILES {
        int id PK
        int user_id FK
        blob embedding
        string model_version
    }
    FACE_PROFILES {
        int id PK
        int user_id FK
        blob embedding
        string model_version
    }
    SESSIONS {
        int id PK
        int user_id FK
        string auth_method
        datetime expires_at
    }
    CONVERSATIONS {
        int id PK
        int user_id FK
        string title
    }
    MESSAGES {
        int id PK
        int conversation_id FK
        string role
        text content
        string ai_source
    }
    MEMORY_FACTS {
        int id PK
        int user_id FK
        string category
        string key
        blob value_encrypted
        bool user_approved
    }
    COMMANDS_LOG {
        int id PK
        int user_id FK
        string command_name
        string status
    }
    SECURITY_AUDIT_LOG {
        int id PK
        int user_id FK
        string event_type
    }
    PLUGINS {
        int id PK
        string name
        string version
        string permissions_json
    }
    SCHEDULED_TASKS {
        int id PK
        int user_id FK
        string task_type
        string cron_expression
    }
    FILE_INDEX {
        int id PK
        string path
        string summary
    }
    SETTINGS {
        int id PK
        int user_id FK
        string key
        string value_json
    }
```

## Design Decisions

- **Embeddings, never raw biometrics.** `voice_profiles` and
  `face_profiles` store vector embeddings, not audio clips or images.
  Embeddings are one-way (can't reconstruct the original voice/face) and
  are encrypted at rest at the application layer.

- **`memory_facts.user_approved` is a hard gate.** The application layer
  must refuse to write a fact with `user_approved = 0` into any AI
  context. This directly implements the "never use personal info
  without authorization" requirement from the spec, at the schema level
  — not just as a code convention.

- **Two separate audit trails.** `commands_log` (what Pegasus *did*) and
  `security_audit_log` (who *tried to authenticate/authorize* and what
  happened) are kept apart so a security review doesn't have to filter
  noise out of routine command history, and vice versa.

- **`plugins.permissions_json` is populated from the plugin manifest at
  install time**, not requested ad hoc at runtime — so a plugin can't
  silently escalate what it's allowed to touch after installation.

- **SQLite by default, MySQL as a config swap.** All datetime columns
  use `TEXT` with `CURRENT_TIMESTAMP` defaults (ISO-8601 strings),
  which is portable to MySQL's `DATETIME` with no data-model changes —
  only the SQLAlchemy dialect/connection string changes.

- **Indexes** are added only for the query patterns already implied by
  the spec (recent messages in a conversation, a user's command history
  over time, security events over time, memory lookup by category, file
  search by path) — not speculatively for every column.

## Validation

`database/schema.sql` was executed against a throwaway SQLite database
during Phase 1 and confirmed to create all 13 tables with no errors
before being committed to this repository.
