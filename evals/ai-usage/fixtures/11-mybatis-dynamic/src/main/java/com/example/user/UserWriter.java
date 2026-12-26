package com.example.user;

import java.util.HashMap;
import java.util.Map;

public interface UserWriter {
    int updateTenantUser(Map<String, Object> arguments);
}

final class UserService {
    private final UserWriter writer;

    UserService(UserWriter writer) {
        this.writer = writer;
    }

    void rename(Long tenantId, Long userId, String nickname) {
        Map<String, Object> arguments = new HashMap<>();
        arguments.put("tenantId", tenantId);
        arguments.put("userId", userId);
        arguments.put("nickname", nickname);
        writer.updateTenantUser(arguments);
    }
}
