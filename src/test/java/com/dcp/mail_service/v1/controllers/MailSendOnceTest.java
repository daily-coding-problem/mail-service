package com.dcp.mail_service.v1.controllers;

import com.resend.Resend;
import com.resend.core.net.RequestOptions;
import com.resend.services.emails.Emails;
import com.resend.services.emails.model.CreateEmailOptions;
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

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the bug this fixes - when Resend accepts a daily email but its answer is lost or late, neither the send
// route's retries nor the api-service asking again within Resend's 24 hours delivers that email a second time.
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
class MailSendOnceTest {
	@Autowired
	private MockMvc mvc;

	@MockBean
	private Resend resend;

	private final Map<String, CreateEmailResponse> acceptedKeys = new HashMap<>();
	private final List<String> delivered = new ArrayList<>();
	private int answersToLose;

	@BeforeEach
	void useTheStandInProvider() throws Exception {
		Emails provider = mock(Emails.class);
		when(resend.emails()).thenReturn(provider);
		when(provider.send(any(), any(RequestOptions.class)))
			.thenAnswer(call -> deliverOncePerKey(call.getArgument(0), call.getArgument(1)));
	}

	@Test
	void anEmailWhoseAnswerIsLateIsDeliveredOnceAndAnsweredAsSent() throws Exception {
		answersToLose = 1;

		send("made-up@example.com", "Two Sum", "<p>Made-up</p>").andExpect(status().isOk());

		assertThat(delivered).containsExactly("made-up@example.com: Two Sum: <p>Made-up</p>");
	}

	@Test
	void askingAgainForAnEmailThatNeverGotAnAnswerDeliversNothingMore() throws Exception {
		answersToLose = 3;

		send("made-up@example.com", "Two Sum", "<p>Made-up</p>").andExpect(status().isServiceUnavailable());
		send("made-up@example.com", "Two Sum", "<p>Made-up</p>").andExpect(status().isOk());

		assertThat(delivered).containsExactly("made-up@example.com: Two Sum: <p>Made-up</p>");
	}

	@Test
	void emailsThatDifferInRecipientSubjectOrContentAreAllDelivered() throws Exception {
		send("made-up@example.com", "Two Sum", "<p>Made-up</p>").andExpect(status().isOk());
		send("made-up-2@example.com", "Two Sum", "<p>Made-up</p>").andExpect(status().isOk());
		send("made-up@example.com", "Three Sum", "<p>Made-up</p>").andExpect(status().isOk());
		send("made-up@example.com", "Two Sum", "<p>Made-up 2</p>").andExpect(status().isOk());

		assertThat(delivered).containsExactly(
			"made-up@example.com: Two Sum: <p>Made-up</p>",
			"made-up-2@example.com: Two Sum: <p>Made-up</p>",
			"made-up@example.com: Three Sum: <p>Made-up</p>",
			"made-up@example.com: Two Sum: <p>Made-up 2</p>");
	}

	// Resend's documented rule: a key it already accepted gets the first answer again, and nothing is delivered.
	private CreateEmailResponse deliverOncePerKey(CreateEmailOptions email, RequestOptions options) {
		String key = options.getIdempotencyKey();
		CreateEmailResponse answer = key == null ? null : acceptedKeys.get(key);

		if (answer == null) {
			delivered.add(email.getTo().getFirst() + ": " + email.getSubject() + ": " + email.getHtml());
			answer = new CreateEmailResponse("made-up-id-" + delivered.size());
			acceptedKeys.put(key, answer);
		}

		if (answersToLose > 0) {
			answersToLose--;
			// The form resend-java 4.13.0 throws when no answer arrives in time.
			throw new RuntimeException(new SocketTimeoutException("timeout"));
		}

		return answer;
	}

	private ResultActions send(String to, String subject, String html) throws Exception {
		return mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON)
			.content("{\"to\":\"%s\",\"from\":null,\"subject\":\"%s\",\"html\":\"%s\"}".formatted(to, subject, html))
			.header("Authorization", "Bearer made-up-service-token"));
	}
}
