package io.github.pomian99.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AggregationConfig {

	/**
	 * Runs the weather, info and fx calls in parallel. Virtual threads are cheap,
	 * so a new one per call is fine for blocking HTTP calls.
	 */
	@Bean(destroyMethod = "close")
	public ExecutorService aggregationExecutor() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}

}
