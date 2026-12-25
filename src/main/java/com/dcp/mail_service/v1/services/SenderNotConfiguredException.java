package com.dcp.mail_service.v1.services;

public class SenderNotConfiguredException extends RuntimeException {
	public SenderNotConfiguredException() {
		super("no sender address is set. Set DEFAULT_FROM_MAIL_ID to an address verified at Resend.");
	}
}
