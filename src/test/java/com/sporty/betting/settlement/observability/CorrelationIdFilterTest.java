package com.sporty.betting.settlement.observability;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

  private final CorrelationIdFilter filter = new CorrelationIdFilter();

  @Test
  void generatesCorrelationId_whenHeaderAbsent() throws Exception {
    var request = new MockHttpServletRequest();
    var response = new MockHttpServletResponse();
    var chain = new MockFilterChain();

    filter.doFilter(request, response, chain);

    String echoed = response.getHeader(CorrelationIdFilter.HEADER);
    assertThat(echoed).isNotBlank();
    assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).as("MDC cleared after request").isNull();
  }

  @Test
  void preservesIncomingCorrelationId() throws Exception {
    var request = new MockHttpServletRequest();
    request.addHeader(CorrelationIdFilter.HEADER, "given-id-123");
    var response = new MockHttpServletResponse();
    FilterChain capturingChain =
        (req, res) ->
            assertThat(MDC.get(CorrelationIdFilter.MDC_KEY))
                .as("MDC populated during request")
                .isEqualTo("given-id-123");

    filter.doFilter(request, response, capturingChain);

    assertThat(response.getHeader(CorrelationIdFilter.HEADER)).isEqualTo("given-id-123");
    assertThat(MDC.get(CorrelationIdFilter.MDC_KEY)).isNull();
  }
}
