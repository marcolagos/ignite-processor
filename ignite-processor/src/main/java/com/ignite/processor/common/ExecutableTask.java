package com.ignite.processor.common;

import java.util.function.Consumer;

public class ExecutableTask<T> {
    private final T data;
    private final Consumer<T> processor;
    private final long estimatedMemoryUsage;

    public ExecutableTask(T data, Consumer<T> processor, long estimatedMemoryUsage) {
        this.data = data;
        this.processor = processor;
        this.estimatedMemoryUsage = estimatedMemoryUsage;
    }

    public void process() {
        processor.accept(data);
    }

    public long getEstimatedMemoryUsage() {
        return this.estimatedMemoryUsage;
    }
}