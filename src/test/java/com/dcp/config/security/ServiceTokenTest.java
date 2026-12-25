package com.dcp.config.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

// Intent: the user's ask - a caller proves itself with "Authorization: Bearer <secret>",
// and an unset secret makes the protected routes refuse everyone.
class ServiceTokenTest {
	private static final String TOKEN = "made-up-service-token";

	@Test
	void acceptsTheBearerTokenThatMatchesTheConfiguredSecret() {
		assertThat(ServiceToken.presentedBy("Bearer " + TOKEN, TOKEN)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {"bearer made-up-service-token", "BEARER made-up-service-token"})
	void acceptsTheBearerSchemeInAnyCase(String header) {
		assertThat(ServiceToken.presentedBy(header, TOKEN)).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = {
		"Bearer made-up-service-token-wrong",
		"Bearer made-up-service",
		"Bearer ",
		"made-up-service-token",
		"Basic made-up-service-token",
	})
	void refusesAnyOtherHeader(String header) {
		assertThat(ServiceToken.presentedBy(header, TOKEN)).isFalse();
	}

	@Test
	void refusesEveryoneWhenNoSecretIsConfigured() {
		assertThat(ServiceToken.presentedBy("Bearer ", "")).isFalse();
		assertThat(ServiceToken.presentedBy("Bearer made-up-service-token", "")).isFalse();
		assertThat(ServiceToken.presentedBy("Bearer made-up-service-token", null)).isFalse();
	}

	@Test
	void refusesAMissingHeader() {
		assertThat(ServiceToken.presentedBy(null, TOKEN)).isFalse();
	}
}
