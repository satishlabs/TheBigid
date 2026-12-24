CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(32)  NOT NULL UNIQUE,
    password_hash   VARCHAR(100) NOT NULL,
    email           VARCHAR(120),
    location        VARCHAR(255),
    country         VARCHAR(80),
    longitude       DOUBLE PRECISION,
    latitude        DOUBLE PRECISION,
    user_type       VARCHAR(16)  NOT NULL DEFAULT 'USER',
    avatar_path     VARCHAR(300),
    date_of_birth   DATE,
    last_login_at   TIMESTAMPTZ,
    last_logout_at  TIMESTAMPTZ,
    notification_count INTEGER NOT NULL DEFAULT 0,
    push_available  INTEGER NOT NULL DEFAULT 3,
    push_reset_on   DATE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT users_type_chk CHECK (user_type IN ('USER', 'ADMIN'))
);

CREATE TABLE roles (
    id         BIGSERIAL PRIMARY KEY,
    role_name  VARCHAR(64) NOT NULL UNIQUE
);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles (id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE posts (
    id                      BIGSERIAL PRIMARY KEY,
    title                   VARCHAR(200),
    body                    VARCHAR(3000),
    type                    VARCHAR(16) NOT NULL,
    category                VARCHAR(32) NOT NULL,
    user_input_category     VARCHAR(64),
    longitude               DOUBLE PRECISION,
    latitude                DOUBLE PRECISION,
    location                VARCHAR(255),
    country                 VARCHAR(80),
    image_path              VARCHAR(300),
    created_by              BIGINT NOT NULL REFERENCES users (id),
    anonymous               BOOLEAN NOT NULL DEFAULT FALSE,
    nsfw                    BOOLEAN NOT NULL DEFAULT FALSE,
    to_field                VARCHAR(80),
    from_field              VARCHAR(80),
    event_date              TIMESTAMPTZ,
    vote_count              INTEGER NOT NULL DEFAULT 0,
    comments_count          INTEGER NOT NULL DEFAULT 0,
    saved_count             INTEGER NOT NULL DEFAULT 0,
    push_count              INTEGER NOT NULL DEFAULT 0,
    popularity              INTEGER NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT posts_type_chk CHECK (type IN ('GENERAL', 'EVENT', 'VISUAL', 'QUESTION', 'LINK')),
    CONSTRAINT posts_category_chk CHECK (category IN ('FUNNY', 'SERIOUS', 'CASUAL', 'SMALL', 'PROVOCATIVE', 'BIG', '____'))
);

CREATE TABLE post_tags (
    post_id BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    tag     VARCHAR(64) NOT NULL,
    PRIMARY KEY (post_id, tag)
);

CREATE TABLE post_votes (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    vote_type       VARCHAR(16),
    up_vote         BOOLEAN NOT NULL DEFAULT FALSE,
    down_vote       BOOLEAN NOT NULL DEFAULT FALSE,
    pushed          BOOLEAN NOT NULL DEFAULT FALSE,
    reported_nsfw   BOOLEAN NOT NULL DEFAULT FALSE,
    nsfw_reason     VARCHAR(255),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (post_id, user_id)
);

CREATE TABLE comments (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content         VARCHAR(2000) NOT NULL,
    like_count      INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE comment_votes (
    id          BIGSERIAL PRIMARY KEY,
    comment_id  BIGINT NOT NULL REFERENCES comments (id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    vote_type   VARCHAR(8) NOT NULL,
    UNIQUE (comment_id, user_id),
    CONSTRAINT comment_votes_type_chk CHECK (vote_type IN ('UP', 'DOWN'))
);

CREATE TABLE replies (
    id              BIGSERIAL PRIMARY KEY,
    comment_id      BIGINT NOT NULL REFERENCES comments (id) ON DELETE CASCADE,
    post_id         BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content         VARCHAR(2000) NOT NULL,
    like_count      INTEGER NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE reply_votes (
    id          BIGSERIAL PRIMARY KEY,
    reply_id    BIGINT NOT NULL REFERENCES replies (id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    vote_type   VARCHAR(8) NOT NULL DEFAULT 'UP',
    UNIQUE (reply_id, user_id)
);

CREATE TABLE saved_posts (
    user_id     BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    post_id     BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, post_id)
);

CREATE TABLE post_follows (
    id                      BIGSERIAL PRIMARY KEY,
    post_id                 BIGINT NOT NULL REFERENCES posts (id) ON DELETE CASCADE,
    follower_id             BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    following_id            BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    notifications_enabled   BOOLEAN NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (post_id, follower_id)
);

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    recipient_id    BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    actor_id        BIGINT REFERENCES users (id) ON DELETE SET NULL,
    post_id         BIGINT REFERENCES posts (id) ON DELETE CASCADE,
    type            VARCHAR(32) NOT NULL,
    status          VARCHAR(16) NOT NULL DEFAULT 'NEW',
    message         VARCHAR(255),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_posts_created_at ON posts (created_at DESC);
CREATE INDEX idx_posts_created_by ON posts (created_by);
CREATE INDEX idx_comments_post ON comments (post_id);
CREATE INDEX idx_notifications_recipient ON notifications (recipient_id, created_at DESC);

INSERT INTO roles (role_name) VALUES ('USER'), ('ADMIN');
