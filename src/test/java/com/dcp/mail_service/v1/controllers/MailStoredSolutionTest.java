package com.dcp.mail_service.v1.controllers;

import com.dcp.api_service.v1.services.SolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Intent: the bug this fixes - once a problem's solution was stored for one subscriber, every email that should
// hold only the problem gave the solution away.
@SpringBootTest(properties = {
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"API_SERVICE_URL=http://api.made-up.test:8080",
	"EMAIL_SERVICE_URL=http://email.made-up.test:3002",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
@AutoConfigureMockMvc
class MailStoredSolutionTest {
	@Autowired
	private MockMvc mvc;

	@Autowired
	private RestTemplate restTemplate;

	@MockBean
	private SolutionService solutionService;

	private MockRestServiceServer services;

	@BeforeEach
	void standInForTheOtherServices() {
		services = MockRestServiceServer.bindTo(restTemplate).build();
	}

	@Test
	void theDailyProblemLeavesOutTheStoredSolution() throws Exception {
		storedProblem("two-sum");
		theRenderedEmail().andExpect(jsonPath("$.solution").isEmpty()).andRespond(withSuccess("made-up", MediaType.TEXT_HTML));

		emailFor(false);
		services.verify();
	}

	@Test
	void theOpenSampleLeavesOutTheStoredSolution() throws Exception {
		storedProblem("random");
		theRenderedEmail().andExpect(jsonPath("$.solution").isEmpty()).andRespond(withSuccess("made-up", MediaType.TEXT_HTML));

		mvc.perform(get("/api/v1/mail/problem/random")).andExpect(status().isOk());
		services.verify();
	}

	@Test
	void theSolutionEmailKeepsIt() throws Exception {
		storedProblem("two-sum");
		theRenderedEmail().andExpect(jsonPath("$.solution").value("<p>Stored</p>")).andRespond(withSuccess("made-up", MediaType.TEXT_HTML));

		emailFor(true);
		services.verify();
	}

	// The scraper stores problems without a solution, so this is how every first solution email starts
	@Test
	void theFirstSolutionEmailWritesAndStoresASolution() throws Exception {
		when(solutionService.getSolutionFromChatGPT(any())).thenReturn("```python\nreturn 1\n```");
		storedProblem("two-sum", "null");
		services.expect(requestTo("http://api.made-up.test:8080/api/v1/problems/two-sum"))
			.andExpect(method(HttpMethod.PUT)).andRespond(withSuccess());
		theRenderedEmail().andExpect(jsonPath("$.solution").value("<pre><code class=\"language-python\">return 1\n</code></pre>\n"))
			.andRespond(withSuccess("made-up", MediaType.TEXT_HTML));

		emailFor(true);
		services.verify();
	}

	private void storedProblem(String path) {
		storedProblem(path, "\"<p>Stored</p>\"");
	}

	private void storedProblem(String path, String solution) {
		services.expect(requestTo("http://api.made-up.test:8080/api/v1/problems/" + path)).andRespond(withSuccess(
			"{\"slug\":\"two-sum\",\"title\":\"Two Sum\",\"content\":\"<p>Made-up</p>\",\"solution\":" + solution + "}",
			MediaType.APPLICATION_JSON));
	}

	private ResponseActions theRenderedEmail() {
		return services.expect(request -> assertThat(request.getURI().toString())
			.startsWith("http://email.made-up.test:3002/api/v1/email/generate"));
	}

	private void emailFor(boolean premium) throws Exception {
		mvc.perform(post("/api/v1/mail/problem/two-sum").contentType(MediaType.APPLICATION_JSON)
				.content("{\"unsubscribeToken\":\"made-up\",\"premium\":%s}".formatted(premium))
				.header("Authorization", "Bearer made-up-service-token"))
			.andExpect(status().isOk());
	}
}
