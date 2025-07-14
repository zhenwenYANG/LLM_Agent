package com.llm.nlp.config;

import org.casbin.casdoor.config.CasdoorConfiguration;
import org.casbin.casdoor.service.CasdoorAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CasdoorConfig {

    @Value("${casdoor.endpoint}")
    private String endpoint;

    @Value("${casdoor.client-id}")
    private String clientId;

    @Value("${casdoor.client-secret}")
    private String clientSecret;

    @Value("${casdoor.jwt-public-key}")
    private String jwtPublicKey;

    @Value("${casdoor.organization-name}")
    private String organizationName;

    @Value("${casdoor.application-name}")
    private String applicationName;

    @Bean
    public CasdoorAuthService casdoorAuthService() {
        CasdoorConfiguration conf = new CasdoorConfiguration();
        conf.setEndpoint(endpoint);
        conf.setClientId(clientId);
        conf.setClientSecret(clientSecret);
        conf.setJwtPublicKey(jwtPublicKey);
        conf.setOrganizationName(organizationName);
        conf.setApplicationName(applicationName);
        return new CasdoorAuthService(conf);
    }
}
