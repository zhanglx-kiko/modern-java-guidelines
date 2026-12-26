package com.example.user;

public final class UserQuery {
    public String find(String nickname, int page, int size) {
        return nickname + ":" + page + ":" + size;
    }
}
