package com.dcp.mail_service.v1.services;

import com.dcp.config.properties.Properties;
import com.dcp.config.properties.enums.EnvironmentName;
import com.dcp.mail_service.v1.entities.Email;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class MailServiceImpl implements MailService {
	private static final Logger logger = LoggerFactory.getLogger(MailServiceImpl.class);

	private final Properties properties;
	private final Resend resend;

	@Autowired
	public MailServiceImpl(Properties properties, Resend resend) {
		this.properties = properties;
		this.resend = resend;
	}

	@Override
	public void sendEmail(Email email) throws ResendException {
		// When using 'Resend', we can only send emails from the 'from' address that is verified in the Resend account.
		// Moreover, we can only send emails to the 'to' address that is verified in the Resend account.
		String to = determineToAddress(email);

		CreateEmailOptions params = buildEmailOptions(to, email);

		try {
			CreateEmailResponse data = resend.emails().send(params);
			logger.info("Email sent: {}", data);
		} catch (RuntimeException e) {
			// resend-java 3.1.0 throws a bare RuntimeException both when Resend refuses an email and when it cannot be reached.
			throw new ResendException(e.getMessage(), e);
		}
	}

	private String determineToAddress(Email email) {
		return properties.getEnvironment().getName().equals(EnvironmentName.DEVELOPMENT.getValue())
			? properties.getMail().getTo()
			: email.getTo();
	}

	private CreateEmailOptions buildEmailOptions(String to, Email email) {
		return CreateEmailOptions.builder()
			.from(email.getFrom())
			.to(to)
			.subject(email.getSubject())
			.html(email.getHtml())
			.build();
	}
}
