package io.github.pomian99.gateway.exception;

public class CityNotFoundException extends RuntimeException {

	public CityNotFoundException(String city) {
		super("City not found: " + city);
	}

}
