package io.github.pomian99.gateway.config;

import feign.RequestInterceptor;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RequestIdForwardingConfig {

	@Bean
	public RequestInterceptor requestIdForwarder() {
		return template -> {
			String requestId = MDC.get(RequestIdFilter.MDC_KEY);
			if (requestId != null) {
				template.header(RequestIdFilter.HEADER, requestId);
			}
		};
	}

}
