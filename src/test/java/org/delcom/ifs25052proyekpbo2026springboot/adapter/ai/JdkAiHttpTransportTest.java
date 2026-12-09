package org.delcom.ifs25052proyekpbo2026springboot.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JdkAiHttpTransportTest {

    @Test
    void postsToLocalHttpServerAndHandlesStatusTimeoutAndInterrupt() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", exchange -> {
            byte[] resp = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.createContext("/err", exchange -> {
            byte[] resp = "error".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.createContext("/slow", exchange -> {
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
            }
            byte[] resp = "late".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();
        try {
            int port = server.getAddress().getPort();
            JdkAiHttpTransport transport = new JdkAiHttpTransport();

            AiHttpResponse ok = transport.post("http://127.0.0.1:" + port + "/ok",
                    Map.of("content-type", "application/json"), "{}", Duration.ofSeconds(2));
            assertEquals(200, ok.statusCode());
            assertEquals("{\"ok\":true}", ok.body());

            AiHttpResponse err = transport.post("http://127.0.0.1:" + port + "/err",
                    Map.of(), "{}", Duration.ofSeconds(2));
            assertEquals(500, err.statusCode());

            assertThrows(IOException.class, () -> transport.post(
                    "http://127.0.0.1:" + port + "/slow", Map.of(), "{}", Duration.ofMillis(50)));
        } finally {
            server.stop(0);
        }

        HttpClient mockClient = mock(HttpClient.class);
        when(mockClient.send(any(), any())).thenThrow(new InterruptedException("interrupted"));
        JdkAiHttpTransport interrupted = new JdkAiHttpTransport(mockClient);
        assertThrows(IOException.class, () -> interrupted.post("http://127.0.0.1:80/x", Map.of(), "{}", Duration.ofSeconds(1)));
        assertTrue(Thread.interrupted());
    }
}
