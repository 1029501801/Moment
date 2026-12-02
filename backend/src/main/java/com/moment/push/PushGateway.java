package com.moment.push;

import java.util.UUID;

public interface PushGateway {
    boolean sendToOwner(String ownerId, String title, UUID taskId);
}
