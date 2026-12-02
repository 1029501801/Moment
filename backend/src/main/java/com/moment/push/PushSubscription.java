package com.moment.push;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;
import java.util.UUID;

@TableName("push_subscription")
public class PushSubscription {
    @TableId(type = IdType.INPUT)
    private UUID id;
    private String ownerId;
    private String endpoint;
    private String p256dh;
    private String auth;
    private String userAgent;
    private Instant createdAt;
    private Instant lastSuccessAt;

    public static PushSubscription create(
            String ownerId,
            String endpoint,
            String p256dh,
            String auth,
            String userAgent,
            Instant createdAt
    ) {
        PushSubscription subscription = new PushSubscription();
        subscription.id = UUID.randomUUID();
        subscription.ownerId = ownerId;
        subscription.endpoint = endpoint;
        subscription.p256dh = p256dh;
        subscription.auth = auth;
        subscription.userAgent = userAgent;
        subscription.createdAt = createdAt;
        return subscription;
    }

    public UUID getId() {
        return id;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getP256dh() {
        return p256dh;
    }

    public String getAuth() {
        return auth;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastSuccessAt() {
        return lastSuccessAt;
    }

    public void setLastSuccessAt(Instant lastSuccessAt) {
        this.lastSuccessAt = lastSuccessAt;
    }
}
