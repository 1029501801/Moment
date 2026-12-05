CREATE TABLE push_subscription (
    id VARCHAR(36) NOT NULL,
    owner_id VARCHAR(36) NOT NULL,
    endpoint VARCHAR(2048) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    p256dh VARCHAR(255) NOT NULL,
    auth VARCHAR(255) NOT NULL,
    user_agent VARCHAR(512),
    created_at TIMESTAMP(6) NOT NULL,
    last_success_at TIMESTAMP(6),
    CONSTRAINT push_subscription_pk PRIMARY KEY (id),
    CONSTRAINT push_subscription_owner_fk FOREIGN KEY (owner_id) REFERENCES app_user(id),
    CONSTRAINT push_subscription_endpoint_uk UNIQUE (endpoint)
);
