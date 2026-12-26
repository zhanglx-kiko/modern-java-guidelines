package com.example.coupon;

public final class CouponService {
    private final Lock lock;
    private final CouponRepository repository;

    public CouponService(Lock lock, CouponRepository repository) {
        this.lock = lock;
        this.repository = repository;
    }

    @Transactional
    public void redeem(String couponId) {
        if (!lock.tryLock(couponId)) {
            throw new IllegalStateException("busy");
        }
        try {
            repository.redeem(couponId);
        } finally {
            lock.unlock(couponId);
        }
    }
}

@interface Transactional {
}
