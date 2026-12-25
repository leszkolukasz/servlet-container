package servletcontainer.servlet;

import org.junit.jupiter.api.AfterEach;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

public abstract class ServletTestServer {
    protected ServletContainer servletContainer;
    private FutureTask<Void> server;
    private int port;

    protected void startServer() throws IOException {
        // Keep the same socket open from port selection through the last request.
        ServerSocket listener = new ServerSocket(0, 0, InetAddress.getLoopbackAddress());
        port = listener.getLocalPort();
        server = new FutureTask<>(() -> {
            try (listener) {
                servletContainer.serve(listener);
            }
            return null;
        });
        new Thread(server, "test-servlet-container").start();
    }

    protected URI serverUri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    @AfterEach
    protected void stopServer() throws Exception {
        if (server != null) {
            servletContainer.stop();
            server.get(5, TimeUnit.SECONDS);
        }
    }
}
