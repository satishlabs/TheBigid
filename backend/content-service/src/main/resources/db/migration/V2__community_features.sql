ALTER TABLE posts ADD COLUMN hidden BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE posts ADD COLUMN accepted_comment_id BIGINT REFERENCES comments (id) ON DELETE SET NULL;

ALTER TABLE comments ADD COLUMN accepted BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE user_follows (
    follower_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    following_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (follower_id, following_id),
    CONSTRAINT user_follows_self_chk CHECK (follower_id <> following_id)
);

CREATE TABLE user_relations (
    actor_id   BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    target_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind       VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (actor_id, target_id),
    CONSTRAINT user_relations_self_chk CHECK (actor_id <> target_id),
    CONSTRAINT user_relations_kind_chk CHECK (kind IN ('MUTE', 'BLOCK'))
);

CREATE TABLE event_rsvps (
    user_id    BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    post_id    BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    reminder   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE event_reminders_sent (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    post_id BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE post_drafts (
    user_id    BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    payload    TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE saved_views (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    name         VARCHAR(80) NOT NULL,
    query_string VARCHAR(500) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE followed_cities (
    user_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    location VARCHAR(80) NOT NULL,
    country  VARCHAR(80) NOT NULL,
    PRIMARY KEY (user_id, location, country)
);

CREATE INDEX idx_user_follows_following ON user_follows (following_id);
CREATE INDEX idx_saved_views_user ON saved_views (user_id, created_at DESC);
CREATE INDEX idx_posts_hidden ON posts (hidden);
