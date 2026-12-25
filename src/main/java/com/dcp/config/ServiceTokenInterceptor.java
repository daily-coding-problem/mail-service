package com.dcp.config;

import com.dcp.config.security.ServiceToken;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import java.io.IOException;
import java.net.URI;

/**
 * Adds the service token to calls made to the api-service only, so the secret
 * never reaches other hosts such as the email service.
 */
public class ServiceTokenInterceptor implements ClientHttpRequestInterceptor {
	private final URI apiBase;
	private final String serviceToken;

	public ServiceTokenInterceptor(String apiUrl, String serviceToken) {
		this.apiBase = URI.create(apiUrl);
		this.serviceToken = serviceToken;
	}

	@Override
	public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
		if (ServiceToken.isConfigured(serviceToken) && isApiCall(request.getURI())) {
			request.getHeaders().set(ServiceToken.HEADER, "Bearer " + serviceToken);
		}

		return execution.execute(request, body);
	}

	private boolean isApiCall(URI uri) {
		return uri.getScheme().equalsIgnoreCase(apiBase.getScheme())
			&& uri.getHost() != null
			&& uri.getHost().equalsIgnoreCase(apiBase.getHost())
			&& uri.getPort() == apiBase.getPort();
	}
}
