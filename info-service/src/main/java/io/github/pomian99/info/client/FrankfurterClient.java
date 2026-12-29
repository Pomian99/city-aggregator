package io.github.pomian99.info.client;

import io.github.pomian99.info.client.dto.FrankfurterRates;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "frankfurter", url = "${frankfurter.url}")
public interface FrankfurterClient {

	// symbols ("EUR,USD") must stay an argument: Feign splits commas in fixed params
	@GetMapping("/v1/latest")
	FrankfurterRates latest(@RequestParam("from") String base, @RequestParam("to") String symbols);

}
