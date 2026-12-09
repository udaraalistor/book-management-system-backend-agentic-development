package com.lolctech.book_manager_ai.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The {@code app.cors.*} settings. {@code app.cors.allowed-origins} is a comma-separated list of
 * the browser origins that may call the API; when it's missing, no origin is allowed.
 */
@ConfigurationProperties("app.cors")
public record CorsProperties(List<String> allowedOrigins) {

	public CorsProperties {
		allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
	}

}
