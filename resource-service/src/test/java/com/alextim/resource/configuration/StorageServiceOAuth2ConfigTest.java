package com.alextim.resource.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class StorageServiceOAuth2ConfigTest {
    @Test
    void storageServiceRequestsIncludeTheAuthorizedBearerToken() {
        OAuth2AuthorizedClientManager authorizedClientManager =
                mock(OAuth2AuthorizedClientManager.class);
        OAuth2AuthorizedClient authorizedClient = mock(OAuth2AuthorizedClient.class);
        OAuth2AccessToken accessToken = mock(OAuth2AccessToken.class);
        when(authorizedClientManager.authorize(any(OAuth2AuthorizeRequest.class)))
                .thenReturn(authorizedClient);
        when(authorizedClient.getAccessToken()).thenReturn(accessToken);
        when(accessToken.getTokenValue()).thenReturn("access-token");

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://storage-service.test")
                .requestInterceptor(
                        new StorageServiceOAuth2Config()
                                .storageServiceOAuth2Interceptor(authorizedClientManager)
                );
        MockRestServiceServer mockServer = MockRestServiceServer.bindTo(builder).build();
        mockServer.expect(requestTo("http://storage-service.test/storages"))
                .andExpect(header("Authorization", "Bearer access-token"))
                .andRespond(withSuccess());

        builder.build()
                .get()
                .uri("/storages")
                .retrieve()
                .toBodilessEntity();

        mockServer.verify();
        verify(authorizedClientManager).authorize(any(OAuth2AuthorizeRequest.class));
    }
}
