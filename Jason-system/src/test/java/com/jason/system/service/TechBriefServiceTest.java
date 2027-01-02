package com.jason.system.service;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import static org.junit.jupiter.api.Assertions.*;

class TechBriefServiceTest
{
    private BriefProperties config()
    {
        var source = new MapConfigurationPropertySource(Map.of(
                "jason.brief.enabled", "false",
                "jason.brief.connect-timeout", "1s",
                "jason.brief.timeout", "2s",
                "jason.brief.max-size", "4",
                "jason.brief.feeds.news", "https://www.ithome.com/rss/",
                "jason.brief.feeds.cases", "https://www.bleepingcomputer.com/feed/",
                "jason.brief.feeds.tips", "https://ubuntu.com/security/notices/rss.xml"));
        return new Binder(source).bind("jason.brief", BriefProperties.class).get();
    }

    @Test
    void bindsSettingsAndSkipsDisabledCollection()
    {
        var settings = config();
        assertEquals(3, settings.feeds().size());
        assertEquals(Duration.ofSeconds(2), settings.timeout());
        assertFalse(settings.enabled());
        new TechBriefService(null, settings).collect();
    }

    @Test
    void boundsChunkedResponsesAndStopsStalledDownloads() throws Exception
    {
        var service = new TechBriefService(null, config());
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var release = new CountDownLatch(1);
        server.createContext("/", exchange -> {
            try (exchange)
            {
                exchange.sendResponseHeaders(200, 0);
                var out = exchange.getResponseBody();
                out.write(new byte[4]);
                out.flush();
                switch (exchange.getRequestURI().getPath())
                {
                    case "/large" -> out.write(1);
                    case "/stall" -> {
                        try
                        {
                            release.await(5, TimeUnit.SECONDS);
                        }
                        catch (InterruptedException e)
                        {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }
        });
        server.start();
        try
        {
            URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            assertEquals(4, service.fetch(HttpRequest.newBuilder(base.resolve("/ok")).build()).body().length);
            var failure = assertThrows(ExecutionException.class,
                    () -> service.fetch(HttpRequest.newBuilder(base.resolve("/large")).build()));
            assertInstanceOf(IOException.class, failure.getCause());
            assertThrows(TimeoutException.class,
                    () -> service.fetch(HttpRequest.newBuilder(base.resolve("/stall")).build()));
        }
        finally
        {
            release.countDown();
            server.stop(0);
        }
    }
}
