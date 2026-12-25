package com.dcp.config.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * The shared secret that proves a caller is another Daily Coding Problem service.
 * Callers send {@code Authorization: Bearer <token>}; the token comes from DCP_SERVICE_TOKEN.
 */
public final class ServiceToken {
	public static final String HEADER = "Authorization";

	private static final String PREFIX = "Bearer ";

	private ServiceToken() {
	}

	public static boolean isConfigured(String expected) {
		return expected != null && !expected.isBlank();
	}

	/**
	 * Compares in constant time so a caller cannot learn the token one character at a time.
	 * An unset token matches nothing, so the protected routes refuse everyone.
	 */
	public static boolean presentedBy(String authorizationHeader, String expected) {
		if (!isConfigured(expected) || authorizationHeader == null) {
			return false;
		}

		if (!authorizationHeader.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
			return false;
		}

		byte[] presented = authorizationHeader.substring(PREFIX.length()).getBytes(StandardCharsets.UTF_8);
		byte[] wanted = expected.getBytes(StandardCharsets.UTF_8);

		return MessageDigest.isEqual(presented, wanted);
	}
}
