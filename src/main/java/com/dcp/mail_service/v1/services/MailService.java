package com.dcp.mail_service.v1.services;

import com.dcp.mail_service.v1.entities.Email;
import com.resend.core.exception.ResendException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;

public interface MailService {
	/**
	 * Returns once Resend has accepted the email. When every attempt fails, the last failure reaches the caller:
	 * the api-service records a problem as sent unless the send route answers with an error.
	 */
	@Retryable(
		maxAttemptsExpression = "${spring.retry.max-attempts}",
		backoff = @Backoff(delayExpression = "${spring.retry.max-delay}"))
	void sendEmail(Email email) throws ResendException;
}
