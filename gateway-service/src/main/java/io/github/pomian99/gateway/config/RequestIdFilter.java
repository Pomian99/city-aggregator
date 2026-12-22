package io.github.pomian99.gateway.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives every request an id, shown in each log line (MDC, see logging.pattern.correlation) and
 * returned in the X-Request-Id header. An id that comes with the request is kept: the gateway
 * passes its id on, so one request can be followed through all services.
 * At the end it logs one line per request: method, path, status and time.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

	public static final String HEADER = "X-Request-Id";
	public static final String MDC_KEY = "requestId";

	// Ids from outside are taken only if short and plain: anything else could forge log lines
	private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		String requestId = requestIdOf(request);
		MDC.put(MDC_KEY, requestId);
		response.setHeader(HEADER, requestId);
		long start = System.nanoTime();
		try {
			chain.doFilter(request, response);
		}
		finally {
			log.info("{} {} -> {} ({} ms)", request.getMethod(), pathWithQuery(request), response.getStatus(),
					(System.nanoTime() - start) / 1_000_000);
			MDC.remove(MDC_KEY);
		}
	}

	// Health checks come every few seconds (Docker) and would drown the useful lines
	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		return request.getRequestURI().startsWith("/actuator");
	}

	private static String requestIdOf(HttpServletRequest request) {
		String incoming = request.getHeader(HEADER);
		if (incoming != null && VALID_ID.matcher(incoming).matches()) {
			return incoming;
		}
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String pathWithQuery(HttpServletRequest request) {
		String query = request.getQueryString();
		return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
	}

}
