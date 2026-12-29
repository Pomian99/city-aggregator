package io.github.pomian99.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class AggregationConfig {

	@Bean(destroyMethod = "close")
	public ExecutorService aggregationExecutor() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}

}
