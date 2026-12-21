package io.github.pomian99.gateway.service;

/**
 * Outcome of one downstream call. EMPTY means "no data, but nothing is broken"
 * (e.g. no exchange rates for this currency); only FAILED makes the response degraded.
 */
record SourceResult<T>(T data, Status status) {

	enum Status { OK, EMPTY, FAILED }

	static <T> SourceResult<T> ok(T data) {
		return new SourceResult<>(data, Status.OK);
	}

	static <T> SourceResult<T> empty() {
		return new SourceResult<>(null, Status.EMPTY);
	}

	static <T> SourceResult<T> failed() {
		return new SourceResult<>(null, Status.FAILED);
	}

	boolean isOk() {
		return status == Status.OK;
	}

	boolean isFailed() {
		return status == Status.FAILED;
	}

}
