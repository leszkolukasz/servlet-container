package servletcontainer.async;

import org.junit.jupiter.api.Test;
import servletcontainer.servlet.ServletContainer;
import servletcontainer.servlet.ServletTestServer;
import servletcontainer.utils.AsyncTimeoutServlet;
import servletcontainer.utils.EmptyServlet;
import servletcontainer.utils.SlowAsyncServlet;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

import static org.junit.Assert.*;

class AsyncServletTest extends ServletTestServer {

    private HttpResponse<String> makeRequest(HttpClient client, HttpRequest request) {
        try {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    @Test
    void testAsyncServlet() throws IOException {
        // It is important that this server uses 1 thread.
        servletContainer = new ServletContainer(1);
        servletContainer.addRoute(SlowAsyncServlet.class, "/slowAsync");
        servletContainer.addRoute(EmptyServlet.class, "/empty");
        startServer();

        HttpClient client = HttpClient.newHttpClient();

        // Make request that will finish in 2 seconds. But this request will not
        // block server because SlowAsyncServlet is async.
        CompletableFuture<Void> asyncRequestFuture = CompletableFuture.runAsync(() -> {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(serverUri("/slowAsync"))
                    .build();
            makeRequest(client, request);
        });

        // Make the synchronous request that will finish before previous one.
        HttpRequest request = HttpRequest.newBuilder()
                .uri(serverUri("/empty"))
                .build();

        var reponse = makeRequest(client, request);
        assertEquals("", reponse.body());
        assertFalse(asyncRequestFuture.isDone());

        asyncRequestFuture.join();
    }

    @Test
    void testAsyncServletTimeout() throws IOException {
        servletContainer = new ServletContainer(1);
        servletContainer.addRoute(AsyncTimeoutServlet.class, "/asyncTimeout");
        startServer();

        HttpClient client = HttpClient.newHttpClient();

        // This servlet will set async timeout to 1s and will sleep for 2s.
        // It should return message if timeout occurred or nothing otherwise.
        HttpRequest request = HttpRequest.newBuilder()
                .uri(serverUri("/asyncTimeout"))
                .build();

        var reponse = makeRequest(client, request);
        assertEquals("ASYNC TIMEOUT", reponse.body().strip());
    }
}