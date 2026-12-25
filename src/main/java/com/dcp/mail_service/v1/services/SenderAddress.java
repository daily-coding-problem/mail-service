package com.dcp.mail_service.v1.services;

import com.dcp.config.properties.Properties;
import com.dcp.config.properties.enums.EnvironmentName;
import com.dcp.mail_service.v1.entities.Email;
import org.springframework.stereotype.Component;

@Component
public class SenderAddress {
	// Resend's shared test sender delivers only to the Resend account's own address, so it is never used outside development.
	private static final String RESEND_TEST_SENDER = "onboarding@resend.dev";

	private final Properties properties;

	public SenderAddress(Properties properties) {
		this.properties = properties;
	}

	/**
	 * In development the configured address always wins, so a request cannot send as a real one.
	 * Elsewhere the configured address is used when the request names none, as the daily email does.
	 */
	public String forEmail(Email email) {
		String configured = properties.getMail().getFrom();

		if (EnvironmentName.DEVELOPMENT.getValue().equals(properties.getEnvironment().getName())) {
			return isSet(configured) ? configured : RESEND_TEST_SENDER;
		}

		if (isSet(email.getFrom())) {
			return email.getFrom();
		}

		if (isSet(configured)) {
			return configured;
		}

		throw new SenderNotConfiguredException();
	}

	private static boolean isSet(String address) {
		return address != null && !address.isBlank();
	}
}
