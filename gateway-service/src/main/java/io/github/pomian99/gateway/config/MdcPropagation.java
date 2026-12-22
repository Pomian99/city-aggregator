package io.github.pomian99.gateway.config;

import org.slf4j.MDC;

import java.util.Map;
import java.util.function.Supplier;

/**
 * MDC (and so the request id) belongs to one thread. The gateway calls the services on other
 * threads: its virtual threads and the circuit breaker's thread pool. A task wrapped here
 * takes the MDC of the thread that created it and restores the previous one when done.
 */
public final class MdcPropagation {

	private MdcPropagation() {
	}

	public static <T> Supplier<T> withMdc(Supplier<T> task) {
		Map<String, String> context = MDC.getCopyOfContextMap();
		return () -> {
			Map<String, String> previous = MDC.getCopyOfContextMap();
			replaceMdc(context);
			try {
				return task.get();
			}
			finally {
				replaceMdc(previous);
			}
		};
	}

	private static void replaceMdc(Map<String, String> context) {
		if (context == null) {
			MDC.clear();
		}
		else {
			MDC.setContextMap(context);
		}
	}

}
