package com.dcp.mail_service.v1.controllers;

import com.resend.Resend;
import com.resend.core.net.RequestOptions;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailOptions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - outside development, the daily email leaves from the address in the settings.
@SpringBootTest(properties = {
	"ENVIRONMENT=production",
	"DEFAULT_FROM_MAIL_ID=made-up-sender@example.com",
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailSenderAddressTest {
	// The api-service leaves the sender out of the daily email, which arrives as null.
	private static final String DAILY_EMAIL = """
		{"to":"made-up@example.com","from":null,"subject":"Daily Coding Problem - Two Sum","html":"<p>Made-up</p>"}
		""";

	@Autowired
	private MockMvc mvc;

	@MockBean
	private Resend resend;

	@Test
	void dailyEmailLeavesFromTheConfiguredAddress() throws Exception {
		Emails provider = mock(Emails.class);
		when(resend.emails()).thenReturn(provider);

		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(DAILY_EMAIL)
				.header("Authorization", "Bearer made-up-service-token"))
			.andExpect(status().isOk());

		ArgumentCaptor<CreateEmailOptions> sent = ArgumentCaptor.forClass(CreateEmailOptions.class);
		verify(provider).send(sent.capture(), any(RequestOptions.class));
		assertThat(sent.getValue().getFrom()).isEqualTo("made-up-sender@example.com");
		assertThat(sent.getValue().getTo()).containsExactly("made-up@example.com");
	}
}
