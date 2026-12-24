CREATE TABLE user_connections (
    id            BIGSERIAL PRIMARY KEY,
    requester_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    addressee_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    status        VARCHAR(16) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT user_connections_self_chk CHECK (requester_id <> addressee_id),
    CONSTRAINT user_connections_status_chk CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED')),
    CONSTRAINT user_connections_pair_uk UNIQUE (requester_id, addressee_id)
);

CREATE TABLE conversations (
    id           BIGSERIAL PRIMARY KEY,
    user_low_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    user_high_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT conversations_order_chk CHECK (user_low_id < user_high_id),
    CONSTRAINT conversations_pair_uk UNIQUE (user_low_id, user_high_id)
);

CREATE TABLE direct_messages (
    id               BIGSERIAL PRIMARY KEY,
    conversation_id  BIGINT NOT NULL REFERENCES conversations (id) ON DELETE CASCADE,
    sender_id        BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    body             TEXT NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at          TIMESTAMPTZ
);

CREATE INDEX idx_user_connections_addressee ON user_connections (addressee_id, status);
CREATE INDEX idx_user_connections_requester ON user_connections (requester_id, status);
CREATE INDEX idx_direct_messages_conversation ON direct_messages (conversation_id, created_at);
