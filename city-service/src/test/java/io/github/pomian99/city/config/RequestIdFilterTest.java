package io.github.pomian99.city.config;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class RequestIdFilterTest {

	private final RequestIdFilter filter = new RequestIdFilter();

	@Test
	void doFilter_requestIdFromGateway_isKeptInMdcAndResponse() throws Exception {
		// given
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/city");
		request.addHeader("X-Request-Id", "abc-123");
		MockHttpServletResponse response = new MockHttpServletResponse();
		AtomicReference<String> idSeenByController = new AtomicReference<>();
		HttpServlet controller = new HttpServlet() {
			@Override
			protected void service(HttpServletRequest req, HttpServletResponse res) {
				idSeenByController.set(MDC.get("requestId"));
			}
		};

		// when
		filter.doFilter(request, response, new MockFilterChain(controller));

		// then
		assertThat(idSeenByController).hasValue("abc-123");
		assertThat(response.getHeader("X-Request-Id")).isEqualTo("abc-123");
		assertThat(MDC.get("requestId")).as("MDC is cleaned up after the request").isNull();
	}

	@Test
	void doFilter_noRequestId_generatesShortId() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(new MockHttpServletRequest("GET", "/internal/city"), response, new MockFilterChain());

		assertThat(response.getHeader("X-Request-Id")).matches("[0-9a-f]{8}");
	}

	@Test
	void doFilter_requestIdTooLong_isReplaced() throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/city");
		request.addHeader("X-Request-Id", "x".repeat(65));
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertThat(response.getHeader("X-Request-Id")).matches("[0-9a-f]{8}");
	}

	@Test
	void doFilter_actuatorRequest_isSkipped() throws Exception {
		MockHttpServletResponse response = new MockHttpServletResponse();

		filter.doFilter(new MockHttpServletRequest("GET", "/actuator/health"), response, new MockFilterChain());

		assertThat(response.getHeader("X-Request-Id")).isNull();
	}

}
