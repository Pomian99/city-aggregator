package io.github.pomian99.gateway.config;

import org.slf4j.MDC;

import java.util.Map;
import java.util.function.Supplier;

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
