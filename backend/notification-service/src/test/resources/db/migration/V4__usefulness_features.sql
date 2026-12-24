ALTER TABLE users
    ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS onboarding_complete BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS nearby_alerts BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS nearby_radius_km INTEGER NOT NULL DEFAULT 25;

ALTER TABLE posts
    ADD COLUMN IF NOT EXISTS pinned_comment_id BIGINT,
    ADD COLUMN IF NOT EXISTS view_count INTEGER NOT NULL DEFAULT 0;

ALTER TABLE comments
    ADD COLUMN IF NOT EXISTS pinned BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ;

ALTER TABLE direct_messages
    ADD COLUMN IF NOT EXISTS attachment_path VARCHAR(300),
    ADD COLUMN IF NOT EXISTS reply_to_id BIGINT;

CREATE TABLE auth_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token       VARCHAR(80) NOT NULL UNIQUE,
    kind        VARCHAR(24) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE local_mailbox (
    id          BIGSERIAL PRIMARY KEY,
    recipient   VARCHAR(120) NOT NULL,
    subject     VARCHAR(200) NOT NULL,
    body        TEXT NOT NULL,
    token       VARCHAR(80),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE poll_options (
    id       BIGSERIAL PRIMARY KEY,
    post_id  BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    label    VARCHAR(80) NOT NULL,
    votes    INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE poll_votes (
    user_id    BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    post_id    BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    option_id  BIGINT NOT NULL REFERENCES poll_options (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE saved_collections (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name       VARCHAR(80) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT saved_collections_user_name_uk UNIQUE (user_id, name)
);

CREATE TABLE saved_collection_items (
    collection_id BIGINT NOT NULL REFERENCES saved_collections (id) ON DELETE CASCADE,
    post_id       BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (collection_id, post_id)
);

CREATE TABLE moderation_actions (
    id         BIGSERIAL PRIMARY KEY,
    post_id    BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    admin_id   BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    action     VARCHAR(24) NOT NULL,
    reason     VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_auth_tokens_user ON auth_tokens (user_id, kind);
CREATE INDEX idx_poll_options_post ON poll_options (post_id);
CREATE INDEX idx_saved_collections_user ON saved_collections (user_id);
