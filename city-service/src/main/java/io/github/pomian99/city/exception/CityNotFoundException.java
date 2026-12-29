package io.github.pomian99.city.exception;

public class CityNotFoundException extends RuntimeException {

	public CityNotFoundException(String query) {
		super("City not found: " + query);
	}

}
