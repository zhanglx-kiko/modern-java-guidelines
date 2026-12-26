package com.example.user;

public final class UserQueryTest {
    @org.junit.jupiter.api.Test
    public void acceptsNormalPage() {
        new UserQuery().find("alice", 1, 20);
    }
}
