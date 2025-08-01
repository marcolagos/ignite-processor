package com.ignite.processor.interfaces;

public interface GrpcServerController {
    void start() throws Exception;
    void stop() throws Exception;
    void blockUntilShutdown() throws InterruptedException;
    boolean isRunning();
    int getPort();
}