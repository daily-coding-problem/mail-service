package com.dcp.config;

import com.dcp.config.properties.Properties;
import com.resend.Resend;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResendConfig {
	@Bean
	public Resend resend(Properties properties) {
		return new Resend(properties.getResend().getApiKey());
	}
}
