package io.github.pomian99.gateway.service;

record SourceResult<T>(T data, Status status) {

	enum Status { OK, NO_DATA, FAILED }

	static <T> SourceResult<T> ok(T data) {
		return new SourceResult<>(data, Status.OK);
	}

	static <T> SourceResult<T> noData() {
		return new SourceResult<>(null, Status.NO_DATA);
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
