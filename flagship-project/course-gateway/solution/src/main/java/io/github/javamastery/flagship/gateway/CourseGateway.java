package io.github.javamastery.flagship.gateway;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class CourseGateway implements AutoCloseable {
    private static final int MAX_BODY = 16 * 1024;
    private final HttpServer server;
    private final ExecutorService workers = Executors.newVirtualThreadPerTaskExecutor();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(500)).build();
    private final int web;
    private final int catalog;

    public static void main(String[] args) throws IOException {
        var gateway = new CourseGateway(Integer.getInteger("gateway.port", 18080),
                Integer.getInteger("web.port", 8080), Integer.getInteger("catalog.port", 18081));
        Runtime.getRuntime().addShutdownHook(new Thread(gateway::close));
        System.out.println("Course gateway: http://127.0.0.1:" + gateway.port());
    }

    CourseGateway(int port, int web, int catalog) throws IOException {
        if (web < 1 || web > 65535 || catalog < 1 || catalog > 65535
                || web == catalog || web == port || catalog == port) {
            throw new IllegalArgumentException("Use distinct gateway, web and catalog ports");
        }
        this.web = web;
        this.catalog = catalog;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.setExecutor(workers);
        server.createContext("/", this::handle);
        server.start();
    }

    int port() {
        return server.getAddress().getPort();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String method = exchange.getRequestMethod();
            var route = Route.match(method, exchange.getRequestURI());
            if (route == null) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
            if (body.length > MAX_BODY) {
                exchange.sendResponseHeaders(413, -1);
                return;
            }
            if (method.equals("GET") && body.length != 0) {
                exchange.sendResponseHeaders(400, -1);
                return;
            }
            int port = route.catalog() ? catalog : web;
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + route.path()))
                    .method(method, HttpRequest.BodyPublishers.ofByteArray(body));
            for (String name : route.requestHeaders()) {
                for (String value : exchange.getRequestHeaders().getOrDefault(name, List.of())) {
                    request.header(name, value);
                }
            }

            var pending = client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            HttpResponse<byte[]> response;
            try {
                response = pending.get(4, TimeUnit.SECONDS);
            } catch (TimeoutException timeout) {
                pending.cancel(true);
                exchange.sendResponseHeaders(504, -1);
                return;
            } catch (InterruptedException interrupted) {
                pending.cancel(true);
                Thread.currentThread().interrupt();
                exchange.sendResponseHeaders(503, -1);
                return;
            } catch (ExecutionException unavailable) {
                exchange.sendResponseHeaders(502, -1);
                return;
            }
            for (String name : route.responseHeaders()) {
                for (String value : response.headers().allValues(name)) {
                    exchange.getResponseHeaders().add(name, value);
                }
            }
            int length = response.body().length;
            exchange.sendResponseHeaders(response.statusCode(), length == 0 ? -1 : length);
            if (length > 0) exchange.getResponseBody().write(response.body());
        }
    }

    @Override
    public void close() {
        server.stop(0);
        workers.shutdownNow();
        client.close();
    }
}
