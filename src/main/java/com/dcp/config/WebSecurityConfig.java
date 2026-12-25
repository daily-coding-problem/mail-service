package com.dcp.config;

import com.dcp.config.properties.Properties;
import com.dcp.config.security.ServiceToken;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Collections;
import java.util.List;

@Configuration
@EnableWebSecurity
public class WebSecurityConfig {
	private static final String SAMPLE_EMAIL_PATH = "/api/v1/mail/problem/random";

	private final Properties.Cors webSecurity;
	private final String serviceToken;

	public WebSecurityConfig(Properties properties) {
		this.webSecurity = properties.getCors();
		this.serviceToken = properties.getAuth().getServiceToken();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		// Configure CORS
		http.cors(cors -> cors.configurationSource(corsConfigurationSource()));

		// Configure headers disabling frame options and XSS protection
		http.headers(headers -> {
			headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable);
			headers.xssProtection(HeadersConfigurer.XXssConfig::disable);
		});

		// Disable CSRF
		http.csrf(AbstractHttpConfigurer::disable);

		// Fail closed: every route needs the service token, except the sample email read,
		// which is open only while it generates content without a solution (no paid call, no write).
		http.authorizeHttpRequests(auth -> auth
			.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
			.requestMatchers(HttpMethod.GET, SAMPLE_EMAIL_PATH).access((authentication, context) ->
				new AuthorizationDecision(isUnsolvedSampleRead(context.getRequest()) || presentsServiceToken(context.getRequest())))
			.anyRequest().access((authentication, context) ->
				new AuthorizationDecision(presentsServiceToken(context.getRequest())))
		);

		http.exceptionHandling(handling -> handling.authenticationEntryPoint((request, response, ex) -> {
			response.setHeader("WWW-Authenticate", "Bearer");
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		}));

		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(webSecurity.getAllowedOrigins());
		configuration.setAllowedMethods(List.of("POST", "GET"));
		configuration.setAllowedHeaders(Collections.singletonList("*"));

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", configuration);

		return source;
	}

	private boolean presentsServiceToken(HttpServletRequest request) {
		return ServiceToken.presentedBy(request.getHeader(ServiceToken.HEADER), serviceToken);
	}

	/**
	 * Open only when provide_solution is absent or exactly "false". Any other value,
	 * including forms Spring would read as true, needs the token, so the check cannot
	 * disagree with the controller about what the parameter means.
	 */
	private static boolean isUnsolvedSampleRead(HttpServletRequest request) {
		String[] values = request.getParameterValues("provide_solution");

		return values == null || (values.length == 1 && "false".equalsIgnoreCase(values[0]));
	}
}
