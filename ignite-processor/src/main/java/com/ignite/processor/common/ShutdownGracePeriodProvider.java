package com.ignite.processor.common;

@FunctionalInterface
public interface ShutdownGracePeriodProvider {
    int getShutdownGracePeriod();
}