package com.dcp.mail_service.v1.controllers;

import com.dcp.api_service.v1.entities.Problem;
import com.dcp.api_service.v1.services.APIService;
import com.dcp.email_service.v1.services.EmailService;
import com.dcp.mail_service.v1.services.MailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the user's ask - an unsigned request cannot send mail, change anything or start
// work that costs money; the sample email read stays open only while it costs nothing.
@SpringBootTest(properties = {
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailRoutesSecurityTest {
	private static final String SENDS_MAIL = """
		{"to":"made-up@example.com","from":"made-up-sender@example.com","subject":"Made-up subject","html":"<p>Made-up</p>"}
		""";
	private static final String USER = """
		{"id":1,"email":"made-up@example.com","isPremium":true,"unsubscribeToken":"made-up-token"}
		""";
	private static final String SIGNED = "Bearer made-up-service-token";

	@Autowired
	private MockMvc mvc;

	@MockBean
	private MailService mailService;

	@MockBean
	private APIService apiService;

	@MockBean
	private EmailService emailService;

	@Test
	void unsignedSendIsRefusedAndSendsNothing() throws Exception {
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(SENDS_MAIL))
			.andExpect(status().isUnauthorized())
			.andExpect(header().string("WWW-Authenticate", "Bearer"));

		verifyNoInteractions(mailService);
	}

	@Test
	void wrongOrSchemelessTokenIsRefused() throws Exception {
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(SENDS_MAIL)
				.header("Authorization", "Bearer made-up-wrong-token"))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(SENDS_MAIL)
				.header("Authorization", "made-up-service-token"))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(mailService);
	}

	@Test
	void signedSendReachesTheMailService() throws Exception {
		mvc.perform(post("/api/v1/mail/send").contentType(MediaType.APPLICATION_JSON).content(SENDS_MAIL)
				.header("Authorization", SIGNED))
			.andExpect(status().isOk());

		verify(mailService).sendEmail(any());
	}

	@Test
	void sampleReadIsOpenWithoutSolution() throws Exception {
		when(apiService.getRandomProblem()).thenReturn(madeUpProblem());
		when(emailService.generate(any(), any())).thenReturn("made-up email body");

		mvc.perform(get("/api/v1/mail/problem/random"))
			.andExpect(status().isOk())
			.andExpect(content().string("made-up email body"));
		mvc.perform(get("/api/v1/mail/problem/random").param("provide_solution", "false"))
			.andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = {"true", "TRUE", "yes", "1", "on", ""})
	void sampleReadWithAnyNonFalseSolutionFlagNeedsTheToken(String flag) throws Exception {
		mvc.perform(get("/api/v1/mail/problem/random").param("provide_solution", flag))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(apiService, emailService);
	}

	@Test
	void sampleReadWithRepeatedFlagNeedsTheToken() throws Exception {
		mvc.perform(get("/api/v1/mail/problem/random?provide_solution=false&provide_solution=false"))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(apiService, emailService);
	}

	@Test
	void sampleReadWithSolutionIsRefusedBeforeAnyPaidWork() throws Exception {
		mvc.perform(get("/api/v1/mail/problem/random").param("provide_solution", "true"))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(apiService, emailService);
	}

	@Test
	void otherReadsNeedTheToken() throws Exception {
		mvc.perform(get("/api/v1/mail/problem/two-sum"))
			.andExpect(status().isUnauthorized());
		mvc.perform(get("/api/v1/mail/problem/two-sum").param("provide_solution", "true"))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/v1/mail/problem/two-sum").contentType(MediaType.APPLICATION_JSON).content(USER))
			.andExpect(status().isUnauthorized());

		verifyNoInteractions(apiService, emailService);
	}

	@Test
	void signedOtherReadIsAccepted() throws Exception {
		when(apiService.getProblemBySlug("two-sum")).thenReturn(madeUpProblem());
		when(emailService.generate(any(), any())).thenReturn("made-up email body");

		MockHttpServletRequestBuilder request = get("/api/v1/mail/problem/two-sum").header("Authorization", SIGNED);
		mvc.perform(request).andExpect(status().isOk());
	}

	private static Problem madeUpProblem() {
		return new Problem(1L, 1, "Made-up problem", "two-sum", "Made-up content", "Easy",
			List.of(), List.of(), List.of(), null, "");
	}
}
