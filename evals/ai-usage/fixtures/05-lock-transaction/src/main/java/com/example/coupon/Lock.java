package com.example.coupon;

public interface Lock {
    boolean tryLock(String key);

    void unlock(String key);
}
