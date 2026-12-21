package io.github.pomian99.info.client;

import io.github.pomian99.info.client.dto.FrankfurterRates;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "frankfurter", url = "${frankfurter.url}")
public interface FrankfurterClient {

	/**
	 * {@code symbols} is a comma-separated list, e.g. "EUR,USD". It must stay a method argument:
	 * Feign splits commas in fixed {@code params} into repeated parameters (to=EUR&to=USD),
	 * and Frankfurter then silently uses only the last one.
	 */
	@GetMapping("/v1/latest")
	FrankfurterRates latest(@RequestParam("from") String base, @RequestParam("to") String symbols);

}
