package com.ignite.processor.interfaces;

import com.ignite.processor.common.ExecutableTask;

public interface Scheduler<T> extends Runnable {
    void start();
    void shutdown();
    void submitTask(ExecutableTask<T> task);
}
