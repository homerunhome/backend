package org.zerozero.homerunhome.train.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.zerozero.homerunhome.common.BusinessException;
import org.zerozero.homerunhome.common.ErrorCode;

class TagoTrainConfigurationTest {
    @Test
    void delayedProviderStopsAtConfiguredReadTimeout() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/GetCtyCodeList", exchange -> {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            var builder = new TagoTrainConfiguration().restClientBuilder(
                    Duration.ofSeconds(1), Duration.ofMillis(100));
            var client = new TagoTrainClient(builder,
                    "http://127.0.0.1:" + server.getAddress().getPort(), "test-service-key");
            assertTimeoutPreemptively(Duration.ofMillis(800), () -> {
                BusinessException error = assertThrows(BusinessException.class, client::findCities);
                assertEquals(ErrorCode.TRAIN_SCHEDULE_PROVIDER_ERROR, error.getErrorCode());
            });
        } finally {
            server.stop(0);
        }
    }
}
