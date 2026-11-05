package com.github.seecret1.common.config.feign;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import feign.Feign;
import feign.FeignException;
import feign.Logger;
import feign.RequestLine;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeignClientLoggerInterceptorTest {

    @Test
    void logsRequestAndResponseStatus() {
        var logger = (ch.qos.logback.classic.Logger) LoggerFactory
                .getLogger(FeignClientLoggerInterceptor.class);
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);

        try {
            TestClient client = Feign.builder()
                    .client((request, options) -> Response.builder()
                            .request(request)
                            .status(503)
                            .reason("Service Unavailable")
                            .headers(Map.of())
                            .body(new byte[0])
                            .build())
                    .logger(new FeignClientLoggerInterceptor())
                    .logLevel(Logger.Level.BASIC)
                    .target(TestClient.class, "http://localhost");

            assertThatThrownBy(client::get).isInstanceOf(FeignException.ServiceUnavailable.class);

            List<String> messages = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .toList();
            assertThat(messages).anyMatch(message -> message.contains(
                    "Feign request -> clientMethod=TestClient#get(), method=GET, url=http://localhost/resource"
            ));
            assertThat(messages).anyMatch(message -> message.contains(
                    "Feign <- response clientMethod=TestClient#get(), status=503, reason=Service Unavailable"
            ));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    interface TestClient {

        @RequestLine("GET /resource")
        String get();
    }
}
