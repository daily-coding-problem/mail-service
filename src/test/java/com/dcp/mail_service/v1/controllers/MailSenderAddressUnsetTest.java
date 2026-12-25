package com.dcp.mail_service.v1.controllers;

import com.dcp.mail_service.v1.services.MailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - outside development, a missing sender address is said plainly instead of sending.
// DEFAULT_FROM_MAIL_ID is left out on purpose, so this also fails if the settings file gains a default address.
@SpringBootTest(properties = {
	"ENVIRONMENT=production",
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailSenderAddressUnsetTest {
	private static final String DAILY_EMAIL = """
		{"to":"made-up@example.com","from":null,"subject":"Daily Coding Problem - Two Sum","html":"<p>Made-up</p>"}
		""";

	@Autowired
	private MockMvc mvc;

	@MockBean
	private MailService mailService;

	@Test
	void dailyEmailIsRefusedNamingTheSettingAndNothingIsSent() throws Exception {
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(DAILY_EMAIL)
				.header("Authorization", "Bearer made-up-service-token"))
			.andExpect(status().isServiceUnavailable())
			.andExpect(content().string(containsString("DEFAULT_FROM_MAIL_ID")));

		verifyNoInteractions(mailService);
	}
}
