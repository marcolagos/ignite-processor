package com.ignite.processor.grpc;

import com.ignite.processor.config.AppConfig;
import com.ignite.processor.config.ServerConfig;
import com.ignite.processor.interfaces.GrpcServerController;
import io.grpc.*;
import io.grpc.protobuf.services.ProtoReflectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Singleton
public class GrpcServerControllerImpl implements GrpcServerController {
    
    private static final Logger log = LoggerFactory.getLogger(GrpcServerControllerImpl.class);

    private final ServerConfig.Grpc grpcConfig;
    private final Server server;

    @Inject
    public GrpcServerControllerImpl(List<BindableService> grpcServices, List<ServerInterceptor> interceptors, AppConfig appConfig) {
        this.grpcConfig = appConfig.getServer().getGrpc();
        this.server = buildServer(grpcServices, interceptors);
    }

    public Server buildServer(List<BindableService> grpcServices, List<ServerInterceptor> interceptors) {
        int maxMessageSize = grpcConfig.getMaxMessageSizeMb() * 1024 * 1024; // MB to bytes
        ServerBuilder<?> serverBuilder = ServerBuilder.forPort(grpcConfig.getPort())
                .maxInboundMessageSize(maxMessageSize)
                .keepAliveTime(grpcConfig.getKeepaliveSeconds(), TimeUnit.SECONDS)
                .keepAliveTimeout(grpcConfig.getKeepaliveTimeoutSeconds(), TimeUnit.SECONDS)
                .permitKeepAliveWithoutCalls(grpcConfig.isKeepaliveWithoutCalls())
                .handshakeTimeout(grpcConfig.getHandshakeTimeoutSeconds(), TimeUnit.SECONDS)
                .addService(ProtoReflectionService.newInstance());

        for (BindableService service : grpcServices) {
            serverBuilder.addService(service);
        }
        for (ServerInterceptor interceptor : interceptors) {
            serverBuilder.intercept(interceptor);
        }
        return serverBuilder.build();
    }


    @Override
    public void start() throws IOException {
        server.start();
        log.info("gRPC server started successfully on port {}", grpcConfig.getPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            log.info("Shutdown hook triggered, stopping gRPC server...");
            try {
                stop();
            } catch (Exception e) {
                log.error("Error during server shutdown", e);
            }
        }));

        log.info("gRPC server is ready to accept connections on port {}", grpcConfig.getPort());
        log.info("Server services: {}", server.getServices());
    }

    @Override
    public void stop() throws InterruptedException {
        if (server != null && !server.isShutdown()) {
            log.info("Initiating graceful shutdown of gRPC server...");
            server.shutdown();
            try {
                if (!server.awaitTermination(grpcConfig.getShutdownGracePeriodSeconds(), TimeUnit.SECONDS)) {
                    log.warn("Server did not terminate within {} seconds, forcing shutdown", grpcConfig.getShutdownGracePeriodSeconds());
                    server.shutdownNow();
                    if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                        log.error("Server did not terminate after forced shutdown");
                    }
                }
                log.info("gRPC server stopped successfully");
            } catch (InterruptedException e) {
                log.error("Interrupted during server shutdown, forcing immediate shutdown");
                server.shutdownNow();
                Thread.currentThread().interrupt();
                throw e;
            }
        }
    }

    @Override
    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            log.info("Waiting for gRPC server termination...");
            server.awaitTermination();
        }
    }

    @Override
    public boolean isRunning() {
        return server != null && !server.isShutdown() && !server.isTerminated();
    }

    @Override
    public int getPort() {
        if (isRunning()) {
            return server.getPort();
        }
        return -1;
    }
}