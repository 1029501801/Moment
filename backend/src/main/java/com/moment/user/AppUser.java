package com.moment.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.Instant;

@TableName("app_user")
public class AppUser {
    @TableId(type = IdType.INPUT)
    private String id;
    private String email;
    private String passwordHash;
    private String timezone;
    private String lastRoamingTaskId;
    private Instant createdAt;

    protected AppUser() {
    }

    public static AppUser create(
            String id,
            String email,
            String passwordHash,
            String timezone,
            Instant createdAt
    ) {
        AppUser user = new AppUser();
        user.id = id;
        user.email = email;
        user.passwordHash = passwordHash;
        user.timezone = timezone;
        user.createdAt = createdAt;
        return user;
    }

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getTimezone() {
        return timezone;
    }

    public String getLastRoamingTaskId() {
        return lastRoamingTaskId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setLastRoamingTaskId(String lastRoamingTaskId) {
        this.lastRoamingTaskId = lastRoamingTaskId;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
