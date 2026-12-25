package com.dcp.mail_service.v1.controllers;

import com.dcp.api_service.v1.entities.Problem;
import com.dcp.api_service.v1.services.ProblemService;
import com.dcp.email_service.v1.services.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

// Intent: the user's ask - this service sends the same header on its own calls to the
// api-service, and only there: the email service never receives the secret.
@SpringBootTest(properties = {
	"DCP_SERVICE_TOKEN=made-up-service-token",
	"API_SERVICE_URL=http://api.made-up.test:8080",
	"EMAIL_SERVICE_URL=http://email.made-up.test:3002",
	"RESEND_API_KEY=made-up-unused",
	"DB_USERNAME=made-up-unused",
	"DB_PASSWORD=made-up-unused",
})
class ServiceTokenOutboundTest {
	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private ProblemService problemService;

	@Autowired
	private EmailService emailService;

	private MockRestServiceServer server;

	@BeforeEach
	void bindMockServer() {
		server = MockRestServiceServer.bindTo(restTemplate).build();
	}

	@Test
	void apiCallCarriesTheServiceToken() {
		server.expect(requestTo("http://api.made-up.test:8080/api/v1/problems/two-sum"))
			.andExpect(method(HttpMethod.GET))
			.andExpect(header("Authorization", "Bearer made-up-service-token"))
			.andRespond(withSuccess("{\"slug\":\"two-sum\",\"title\":\"Made-up problem\"}", MediaType.APPLICATION_JSON));

		Problem problem = problemService.getProblemBySlug("two-sum");

		assertThat(problem.getSlug()).isEqualTo("two-sum");
		server.verify();
	}

	@Test
	void emailServiceCallDoesNotCarryTheServiceToken() {
		server.expect(requestTo("http://email.made-up.test:3002/api/v1/email/generate"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(request -> assertThat(request.getHeaders().containsKey("Authorization")).isFalse())
			.andRespond(withSuccess("<p>Made-up</p>", MediaType.TEXT_PLAIN));

		Problem problem = new Problem(1L, 1, "Made-up problem", "two-sum", "Made-up content", "Easy",
			List.of(), List.of(), List.of(), null, "");
		emailService.generate(problem, null);

		server.verify();
	}
}
