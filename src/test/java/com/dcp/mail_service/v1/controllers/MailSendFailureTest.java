package com.dcp.mail_service.v1.controllers;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.core.net.RequestOptions;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.net.ConnectException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - when Resend refuses an email or cannot be reached, the send route answers its caller
// with an error after its retries, so the api-service does not record a problem as sent that nobody received.
@SpringBootTest(properties = {
	"ENVIRONMENT=production",
	"DEFAULT_FROM_MAIL_ID=made-up-sender@example.com",
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"RESEND_API_KEY=made-up-unused",
	"RETRY_MAX_ATTEMPTS=3",
	"RETRY_MAX_DELAY=1",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailSendFailureTest {
	private static final String DAILY_EMAIL = """
		{"to":"made-up@example.com","from":null,"subject":"Daily Coding Problem - Two Sum","html":"<p>Made-up</p>"}
		""";

	// Both in the form resend-java 4.13.0 throws them.
	private static final ResendException REFUSED = new ResendException(403,
		"{\"statusCode\":403,\"message\":\"The example.com domain is not verified.\",\"name\":\"validation_error\"}");
	private static final RuntimeException UNREACHABLE = new RuntimeException(
		new ConnectException("Failed to connect to api.resend.com/203.0.113.1:443"));

	@Autowired
	private MockMvc mvc;

	@MockBean
	private Resend resend;

	private final Emails provider = mock(Emails.class);

	@BeforeEach
	void useTheStandInProvider() {
		when(resend.emails()).thenReturn(provider);
	}

	@Test
	void aRefusedEmailIsAnsweredWithTheReasonAfterEveryTry() throws Exception {
		when(provider.send(any(), any(RequestOptions.class))).thenThrow(REFUSED);

		sendDailyEmail()
			.andExpect(status().isServiceUnavailable())
			.andExpect(content().string(containsString("The example.com domain is not verified.")));

		verify(provider, times(3)).send(any(), any(RequestOptions.class));
	}

	@Test
	void anUnreachableProviderIsAnsweredWithAnErrorAfterEveryTry() throws Exception {
		when(provider.send(any(), any(RequestOptions.class))).thenThrow(UNREACHABLE);

		sendDailyEmail()
			.andExpect(status().isServiceUnavailable())
			.andExpect(content().string(containsString("Failed to connect to api.resend.com")));

		verify(provider, times(3)).send(any(), any(RequestOptions.class));
	}

	@Test
	void anEmailAcceptedOnALaterTryIsAnsweredAsSentAndNotSentAgain() throws Exception {
		when(provider.send(any(), any(RequestOptions.class))).thenThrow(UNREACHABLE).thenReturn(new CreateEmailResponse("made-up-id"));

		sendDailyEmail().andExpect(status().isOk());

		verify(provider, times(2)).send(any(), any(RequestOptions.class));
	}

	private ResultActions sendDailyEmail() throws Exception {
		return mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(DAILY_EMAIL)
			.header("Authorization", "Bearer made-up-service-token"));
	}
}
