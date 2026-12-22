package io.github.pomian99.info.exception;

import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(CurrencyNotFoundException.class)
	public ProblemDetail handleCurrencyNotFound(CurrencyNotFoundException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(ExternalApiException.class)
	public ProblemDetail handleExternalApiError(ExternalApiException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
	}

	// Our own limit for an external API (resilience4j.ratelimiter) was reached
	@ExceptionHandler(RequestNotPermitted.class)
	public ProblemDetail handleRequestLimit(RequestNotPermitted ex) {
		log.warn(ex.getMessage());
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
				"Request limit for an external API reached, try again later");
	}

	// Anything unexpected: log it in full, but do not show internals to the caller.
	// Spring's own errors (validation, missing parameter...) are handled by the base class as 400s.
	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnknown(Exception ex) {
		log.error("Unhandled exception", ex);
		return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Unknown error");
	}

}
