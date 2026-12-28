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
    private final URI web;
    private final URI catalog;

    public static void main(String[] args) throws IOException {
        String address = System.getProperty("gateway.address", "127.0.0.1");
        var gateway = new CourseGateway(address, Integer.getInteger("gateway.port", 18080),
                endpoint(System.getProperty("web.host", "127.0.0.1"), Integer.getInteger("web.port", 8080)),
                endpoint(System.getProperty("catalog.host", "127.0.0.1"), Integer.getInteger("catalog.port", 18081)));
        Runtime.getRuntime().addShutdownHook(new Thread(gateway::close));
        System.out.println("Course gateway: http://" + address + ":" + gateway.port());
    }

    CourseGateway(int port, int web, int catalog) throws IOException {
        this("127.0.0.1", port, endpoint("127.0.0.1", web), endpoint("127.0.0.1", catalog));
    }

    static URI endpoint(String host, int port) {
        if (!host.matches("[A-Za-z0-9.-]+") || port < 1 || port > 65535) {
            throw new IllegalArgumentException("Expected a host and TCP port");
        }
        URI uri = URI.create("http://" + host + ":" + port);
        if (uri.getHost() == null) throw new IllegalArgumentException("Invalid upstream host");
        return uri;
    }

    private CourseGateway(String address, int port, URI web, URI catalog) throws IOException {
        if (web.equals(catalog) || web.getPort() == port || catalog.getPort() == port) {
            throw new IllegalArgumentException("Use distinct gateway and upstream endpoints");
        }
        this.web = web;
        this.catalog = catalog;
        server = HttpServer.create(new InetSocketAddress(address, port), 0);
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
            URI upstream = route.catalog() ? catalog : web;
            var request = HttpRequest.newBuilder(upstream.resolve(route.path()))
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
