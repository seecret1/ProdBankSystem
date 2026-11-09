package com.github.seecret1.common.security;

import com.github.seecret1.common.config.InternalApiKeyProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class InternalApiKeyFilterTest {

    private static final String HEADER_NAME = "X-Test-Internal-Api-Key";
    private static final String API_KEY = "test-api-key";

    private final InternalApiKeyFilter filter = new InternalApiKeyFilter(
            new InternalApiKeyProperties(API_KEY, HEADER_NAME)
    );

    @Test
    void shouldContinueChainWhenApiKeyIsValid() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, API_KEY);
        var response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void shouldRejectRequestWhenApiKeyIsMissing() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void shouldRejectRequestWhenApiKeyIsInvalid() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, "invalid-api-key");
        var response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(401);
    }
}
