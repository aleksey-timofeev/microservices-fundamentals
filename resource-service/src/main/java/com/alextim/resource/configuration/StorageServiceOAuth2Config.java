package com.alextim.resource.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

@Configuration
public class StorageServiceOAuth2Config {
    private static final String CLIENT_REGISTRATION_ID = "storage-service";
    private static final String PRINCIPAL_NAME = "resource-service";

    @Bean
    OAuth2AuthorizedClientManager storageServiceAuthorizedClientManager(
            ClientRegistrationRepository clientRegistrationRepository,
            OAuth2AuthorizedClientService authorizedClientService
    ) {
        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                        clientRegistrationRepository,
                        authorizedClientService
                );
        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder()
                        .clientCredentials()
                        .build()
        );
        return manager;
    }

    @Bean
    ClientHttpRequestInterceptor storageServiceOAuth2Interceptor(
            OAuth2AuthorizedClientManager authorizedClientManager
    ) {
        return (request, body, execution) -> {
            var authorizeRequest = OAuth2AuthorizeRequest
                    .withClientRegistrationId(CLIENT_REGISTRATION_ID)
                    .principal(PRINCIPAL_NAME)
                    .build();
            var authorizedClient = authorizedClientManager.authorize(authorizeRequest);
            if (authorizedClient == null) {
                throw new IllegalStateException(
                        "Could not acquire an OAuth2 access token for Storage Service"
                );
            }

            request.getHeaders().setBearerAuth(
                    authorizedClient.getAccessToken().getTokenValue()
            );
            return execution.execute(request, body);
        };
    }
}
