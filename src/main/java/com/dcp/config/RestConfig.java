package com.dcp.config;

import com.dcp.config.properties.Properties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestConfig {
	@Bean
	public RestTemplate restTemplate(Properties properties) {
		RestTemplate restTemplate = new RestTemplate();
		restTemplate.getInterceptors().add(new ServiceTokenInterceptor(
			properties.getServices().getApi().getUrl(),
			properties.getAuth().getServiceToken()
		));

		return restTemplate;
	}
}
