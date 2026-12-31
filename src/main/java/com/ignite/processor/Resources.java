package com.ignite.processor;

/**
 * What a job is expected to use while it runs.
 *
 * @param memoryBytes estimated peak memory, in bytes
 * @param cpus        CPU cores the job keeps busy; use 0 for jobs that mostly wait on I/O
 */
public record Resources(long memoryBytes, int cpus) {

    public Resources {
        if (memoryBytes < 0 || cpus < 0) {
            throw new IllegalArgumentException("Resources must not be negative: memoryBytes=" + memoryBytes + ", cpus=" + cpus);
        }
    }

    public static Resources of(long memoryBytes, int cpus) {
        return new Resources(memoryBytes, cpus);
    }

    boolean fitsWithin(Resources other) {
        return memoryBytes <= other.memoryBytes && cpus <= other.cpus;
    }

    Resources plus(Resources other) {
        return new Resources(memoryBytes + other.memoryBytes, cpus + other.cpus);
    }

    Resources minus(Resources other) {
        return new Resources(memoryBytes - other.memoryBytes, cpus - other.cpus);
    }
}
