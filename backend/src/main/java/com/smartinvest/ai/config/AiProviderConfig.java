package com.smartinvest.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartinvest.ai.AiProvider;
import com.smartinvest.ai.OpenAiCompatibleAiProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(AiProperties.class)
public class AiProviderConfig {

    @Bean
    public AiProvider aiProvider(AiProperties properties, ObjectMapper objectMapper) {
        String provider = properties.getProvider();
        if (provider == null || !provider.equalsIgnoreCase("groq")) {
            throw new IllegalStateException(
                "Unsupported AI provider: '" + provider + "'. Only 'groq' is supported."
            );
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout((int) properties.getConnectTimeout().toMillis());
        factory.setReadTimeout((int) properties.getReadTimeout().toMillis());
        return new OpenAiCompatibleAiProvider(properties, RestClient.builder().requestFactory(factory), objectMapper);
    }
}
