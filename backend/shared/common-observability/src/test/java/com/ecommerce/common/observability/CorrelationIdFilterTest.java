package com.ecommerce.common.observability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void cleanup() {
        MDC.clear();
    }

    @Test
    void generatesCorrelationIdWhenHeaderMissingAndCleansUpMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] capturedInChain = new String[1];
        FilterChain chain = (req, res) -> capturedInChain[0] = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);

        filter.doFilter(request, response, chain);

        assertThat(capturedInChain[0]).isNotBlank();
        assertThat(response.getHeader(CorrelationConstants.HEADER_CORRELATION_ID))
                .isEqualTo(capturedInChain[0]);
        assertThat(MDC.get(CorrelationConstants.MDC_CORRELATION_ID)).isNull();
    }

    @Test
    void preservesValidIncomingCorrelationAndCausationIds() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationConstants.HEADER_CORRELATION_ID, "corr-12345_abc");
        request.addHeader(CorrelationConstants.HEADER_CAUSATION_ID, "cause-999");
        MockHttpServletResponse response = new MockHttpServletResponse();

        final String[] captured = new String[2];
        FilterChain chain = (req, res) -> {
            captured[0] = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);
            captured[1] = MDC.get(CorrelationConstants.MDC_CAUSATION_ID);
        };

        filter.doFilter(request, response, chain);

        assertThat(captured[0]).isEqualTo("corr-12345_abc");
        assertThat(captured[1]).isEqualTo("cause-999");
        assertThat(response.getHeader(CorrelationConstants.HEADER_CORRELATION_ID)).isEqualTo("corr-12345_abc");
        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    @Test
    void rejectsUnsafeHeaderContainingNewlinesToPreventLogInjection() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationConstants.HEADER_CORRELATION_ID, "bad\nforged-log-line");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            String corr = MDC.get(CorrelationConstants.MDC_CORRELATION_ID);
            assertThat(corr).doesNotContain("\n").isNotEqualTo("bad\nforged-log-line");
        });
    }

    @Test
    void restoresPreviousMdcEvenWhenChainThrows() {
        MDC.put(CorrelationConstants.MDC_CORRELATION_ID, "outer-corr");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationConstants.HEADER_CORRELATION_ID, "inner-corr");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain throwingChain = (req, res) -> {
            throw new ServletException("boom");
        };

        assertThatThrownBy(() -> filter.doFilter(request, response, throwingChain))
                .isInstanceOf(ServletException.class);
        assertThat(MDC.get(CorrelationConstants.MDC_CORRELATION_ID)).isEqualTo("outer-corr");
    }
}
