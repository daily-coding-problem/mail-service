package com.dcp.mail_service.v1.controllers;

import com.resend.Resend;
import com.resend.core.net.RequestOptions;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - a mail app can offer its own unsubscribe button, which uses the address of the link in
// the email. No other link is ever offered as one, because the mail app requests it without the reader opening it.
@SpringBootTest(properties = {
	"ENVIRONMENT=production",
	"DEFAULT_FROM_MAIL_ID=made-up-sender@example.com",
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailUnsubscribeHeadersTest {
	@Autowired
	private MockMvc mvc;

	@MockBean
	private Resend resend;

	@Test
	void theUnsubscribeLinkIsOfferedToTheMailApp() throws Exception {
		assertThat(headersSentWith("<a href='https://example.com/other'>Other</a>"
			+ "<a style='color:#000' href='https://api.example.com/unsubscribe?token=a%2Bb&amp;x=1' rel='unsubscribe'>Unsubscribe</a>"))
			.isEqualTo(Map.of(
				"List-Unsubscribe", "<https://api.example.com/unsubscribe?token=a%2Bb&x=1>",
				"List-Unsubscribe-Post", "List-Unsubscribe=One-Click"));
	}

	@Test
	void aLinkInTheProblemTextDoesNotReplaceTheFootersLink() throws Exception {
		assertThat(headersSentWith("<a rel='unsubscribe' href='https://elsewhere.example/'>x</a>"
			+ "<a rel='unsubscribe' href='https://api.example.com/unsubscribe?token=t'>Unsubscribe</a>"))
			.containsEntry("List-Unsubscribe", "<https://api.example.com/unsubscribe?token=t>");
	}

	// Mail apps accept only https for a one-click unsubscribe (RFC 8058)
	@ParameterizedTest
	@ValueSource(strings = {
		"<p>No link</p>",
		"<a href='https://api.example.com/unsubscribe?token=t'>Unsubscribe</a>",
		"<a rel='unsubscribe' href='#'>Unsubscribe</a>",
		"<a rel='unsubscribe' href='http://localhost:8080/unsubscribe?token=t'>Unsubscribe</a>",
		"<a rel='unsubscribe' href='https://api.example.com/a&gt;, &lt;https://elsewhere.example/'>Unsubscribe</a>",
		"<a rel='unsubscribe' href='https://api.example.com/a&#13;&#10;Bcc: made-up@example.com'>Unsubscribe</a>",
	})
	void anEmailWithoutAUsableLinkIsSentWithoutTheHeaders(String html) throws Exception {
		assertThat(headersSentWith(html)).isNullOrEmpty();
	}

	private Map<String, String> headersSentWith(String html) throws Exception {
		Emails provider = mock(Emails.class);
		when(resend.emails()).thenReturn(provider);
		when(provider.send(any(), any(RequestOptions.class))).thenReturn(new CreateEmailResponse("made-up-id"));

		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON)
				.content("{\"to\":\"made-up@example.com\",\"subject\":\"Two Sum\",\"html\":\"%s\"}".formatted(html))
				.header("Authorization", "Bearer made-up-service-token"))
			.andExpect(status().isOk());

		ArgumentCaptor<CreateEmailOptions> sent = ArgumentCaptor.forClass(CreateEmailOptions.class);
		verify(provider).send(sent.capture(), any(RequestOptions.class));

		return sent.getValue().getHeaders();
	}
}
