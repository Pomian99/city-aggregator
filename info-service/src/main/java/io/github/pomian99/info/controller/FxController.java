package io.github.pomian99.info.controller;

import io.github.pomian99.info.dto.FxResponse;
import io.github.pomian99.info.service.CurrencyService;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/fx")
@RequiredArgsConstructor
public class FxController {

	private final CurrencyService currencyService;

	@GetMapping
	public FxResponse getRates(@RequestParam @Pattern(regexp = "[A-Za-z]{2}") String country) {
		return currencyService.getRates(country);
	}

}
