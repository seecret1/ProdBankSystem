package com.github.seecret1.common.config.feign;

import feign.Logger;
import feign.Request;
import feign.Response;
import org.slf4j.LoggerFactory;

public final class FeignClientLoggerInterceptor extends Logger {

    private static final org.slf4j.Logger LOG =
            LoggerFactory.getLogger(FeignClientLoggerInterceptor.class);

    @Override
    protected void logRequest(String configKey, Level logLevel, Request request) {
        LOG.info(
                "Feign request -> clientMethod={}, method={}, url={}",
                configKey, request.httpMethod(), request.url()
        );
    }

    @Override
    protected Response logAndRebufferResponse(
            String configKey,
            Level logLevel,
            Response response,
            long elapsedTime
    ) {
        LOG.info(
                "Feign <- response clientMethod={}, status={}, reason={}, elapsedTimeMs={}",
                configKey, response.status(), response.reason(), elapsedTime
        );
        return response;
    }

    @Override
    protected void log(String configKey, String format, Object... args) {
        LOG.debug("{}{}", methodTag(configKey), String.format(format, args));
    }
}
