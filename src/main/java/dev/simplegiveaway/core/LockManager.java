/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.core;

/**
 * The hard lock: only one wheel (real or test) can be in the world at a time. Taken when a wheel is
 * built, released only after it has fully despawned.
 */
public final class LockManager {
    private boolean wheelBusy;

    public synchronized boolean tryAcquire() {
        if (wheelBusy) {
            return false;
        }
        wheelBusy = true;
        return true;
    }

    public synchronized void release() {
        wheelBusy = false;
    }

    public synchronized boolean busy() {
        return wheelBusy;
    }
}
