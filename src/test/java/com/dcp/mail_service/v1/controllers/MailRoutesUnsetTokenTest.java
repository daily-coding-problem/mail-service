package com.dcp.mail_service.v1.controllers;

import com.dcp.api_service.v1.services.APIService;
import com.dcp.email_service.v1.services.EmailService;
import com.dcp.mail_service.v1.services.MailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - when DCP_SERVICE_TOKEN is unset, the protected routes refuse everyone.
@SpringBootTest(properties = {
	"DCP_SERVICE_TOKEN=",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailRoutesUnsetTokenTest {
	private static final String SENDS_MAIL = """
		{"to":"made-up@example.com","from":"made-up-sender@example.com","subject":"Made-up subject","html":"<p>Made-up</p>"}
		""";

	@Autowired
	private MockMvc mvc;

	@MockBean
	private MailService mailService;

	@MockBean
	private APIService apiService;

	@MockBean
	private EmailService emailService;

	@Test
	void everyProtectedRouteRefusesEveryoneEvenWithAnEmptyBearer() throws Exception {
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(SENDS_MAIL)
				.header("Authorization", "Bearer "))
			.andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/mail/problem/two-sum").header("Authorization", "Bearer "))
			.andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/mail/problem/random").param("provide_solution", "true"))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(mailService, apiService, emailService);
	}
}
