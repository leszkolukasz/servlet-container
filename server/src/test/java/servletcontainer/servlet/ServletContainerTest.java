package servletcontainer.servlet;

import org.junit.jupiter.api.Test;
import servletcontainer.utils.SlowServlet;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class ServletContainerTest extends ServletTestServer {

    private void makeRequest(HttpClient client, HttpRequest request) {
        try {
            client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Test
    void multithreading() throws IOException, InterruptedException {
        servletContainer = new ServletContainer(2);
        servletContainer.addRoute(SlowServlet.class, "/slow");
        startServer();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(serverUri("/slow"))
                .GET()
                .build();

        var client = HttpClient.newBuilder()
                .build();

        assertTimeoutPreemptively(Duration.ofMillis(6000), () -> {
            Thread t1 = new Thread(() -> {makeRequest(client, request);});
            Thread t2 = new Thread(() -> {makeRequest(client, request);});

            t1.start();
            t2.start();
            t1.join();
            t2.join();
        });

        Thread t1 = new Thread(() -> {makeRequest(client, request);});
        Thread t2 = new Thread(() -> {makeRequest(client, request);});
        Thread t3 = new Thread(() -> {makeRequest(client, request);});

        long start = System.currentTimeMillis();
        t1.start();
        t2.start();
        t3.start();
        t1.join();
        t2.join();
        t3.join();
        assertTrue(System.currentTimeMillis()-start >= 10000);
    }

    @Test
    void notFound() throws IOException, InterruptedException {
        servletContainer = new ServletContainer(2);
        startServer();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(serverUri("/notfound"))
                .GET()
                .build();

        var client = HttpClient.newBuilder()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(404, response.statusCode());
    }
}