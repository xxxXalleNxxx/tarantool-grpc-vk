package ru.arapov.server;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import ru.arapov.wrapper.TarantoolClientWrapper;
import ru.arapov.service.KvStoreService;
import java.util.logging.Logger;

public class KvServer {

    private static final Logger log = Logger.getLogger(KvServer.class.getName());
    private final Server server;
    private final TarantoolClientWrapper tarantool;

    public KvServer(int grpcPort, String tarantoolHost, int tarantoolPort) {
        this.tarantool = new TarantoolClientWrapper(tarantoolHost, tarantoolPort);
        this.server = ServerBuilder.forPort(grpcPort)
                .addService(new KvStoreService(tarantool))
                .build();
    }

    public void start() throws Exception {
        server.start();

        log.info("gRPC server started on port: " + server.getPort());
        log.info("Tarantool connected");

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                KvServer.this.stop();
            } catch (Exception e) {
                log.warning("Shutdown error: " + e.getMessage());
            }
        }));
    }

    public void stop() throws Exception {
        if (server != null) {
            server.shutdown();
        }
        if (tarantool != null) {
            tarantool.close();
        }
    }

    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) throws Exception {
        KvServer server = new KvServer(8080, "localhost", 3301);
        server.start();
        server.blockUntilShutdown();
    }
}
