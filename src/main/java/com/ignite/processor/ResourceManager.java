package com.ignite.processor;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/** Tracks how much of the budget is free. Only the dispatcher thread acquires; any thread may release. */
final class ResourceManager {

    private final Resources budget;
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition released = lock.newCondition();
    private Resources available;

    ResourceManager(Resources budget) {
        this.budget = budget;
        this.available = budget;
    }

    Resources budget() {
        return budget;
    }

    Resources available() {
        lock.lock();
        try {
            return available;
        } finally {
            lock.unlock();
        }
    }

    /** Waits until the request fits, then reserves it. The request must fit within the whole budget. */
    void acquire(Resources request) {
        lock.lock();
        try {
            while (!request.fitsWithin(available)) {
                released.awaitUninterruptibly();
            }
            available = available.minus(request);
        } finally {
            lock.unlock();
        }
    }

    void release(Resources request) {
        lock.lock();
        try {
            available = available.plus(request);
            released.signal();
        } finally {
            lock.unlock();
        }
    }
}
