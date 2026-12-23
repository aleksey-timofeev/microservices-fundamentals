package com.alextim.resource.configuration;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.security.oauth2.client.autoconfigure.OAuth2ClientAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class StorageServiceOAuth2ClientCredentialsTest {
    private static final String CLIENT_ID = "resource-service";
    private static final String CLIENT_SECRET = "resource-service-secret";

    @Test
    void clientSecretPostAcquiresTokenAndAddsBearerHeaderToStorageRequest() throws IOException {
        AtomicReference<String> tokenRequestBody = new AtomicReference<>();
        AtomicReference<String> tokenRequestContentType = new AtomicReference<>();
        AtomicReference<String> storageAuthorization = new AtomicReference<>();
        AtomicInteger tokenRequests = new AtomicInteger();

        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/token", exchange -> {
            tokenRequests.incrementAndGet();
            tokenRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            tokenRequestContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            respond(exchange, 200,
                    "{\"access_token\":\"storage-access-token\",\"token_type\":\"Bearer\",\"expires_in\":300}");
        });
        server.createContext("/storages", exchange -> {
            storageAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            respond(exchange, 200, "[]");
        });
        server.start();

        try {
            String baseUrl = "http://localhost:" + server.getAddress().getPort();
            new ApplicationContextRunner()
                    .withConfiguration(AutoConfigurations.of(OAuth2ClientAutoConfiguration.class))
                    .withUserConfiguration(StorageServiceOAuth2Config.class)
                    .withPropertyValues(
                            "spring.security.oauth2.client.registration.storage-service.provider=keycloak",
                            "spring.security.oauth2.client.registration.storage-service.authorization-grant-type=client_credentials",
                            "spring.security.oauth2.client.registration.storage-service.client-authentication-method=client_secret_post",
                            "spring.security.oauth2.client.registration.storage-service.client-id=" + CLIENT_ID,
                            "spring.security.oauth2.client.registration.storage-service.client-secret=" + CLIENT_SECRET,
                            "spring.security.oauth2.client.provider.keycloak.token-uri=" + baseUrl + "/token"
                    )
                    .run(context -> {
                        assertThat(context).hasNotFailed();
                        ClientRegistrationRepository registrations =
                                context.getBean(ClientRegistrationRepository.class);
                        ClientRegistration registration =
                                registrations.findByRegistrationId("storage-service");
                        assertThat(registration.getClientAuthenticationMethod().getValue())
                                .isEqualTo("client_secret_post");
                        assertThat(registration.getClientId()).isEqualTo(CLIENT_ID);

                        ClientHttpRequestInterceptor interceptor =
                                context.getBean("storageServiceOAuth2Interceptor",
                                        ClientHttpRequestInterceptor.class);
                        RestClient.builder()
                                .baseUrl(baseUrl)
                                .requestInterceptor(interceptor)
                                .build()
                                .get()
                                .uri("/storages")
                                .retrieve()
                                .toBodilessEntity();
                        RestClient.builder()
                                .baseUrl(baseUrl)
                                .requestInterceptor(interceptor)
                                .build()
                                .get()
                                .uri("/storages")
                                .retrieve()
                                .toBodilessEntity();

                        assertThat(tokenRequestContentType.get())
                                .startsWith("application/x-www-form-urlencoded");
                        assertThat(tokenRequestBody.get())
                                .contains("grant_type=client_credentials")
                                .contains("client_id=" + CLIENT_ID)
                                .contains("client_secret=" + CLIENT_SECRET);
                        assertThat(storageAuthorization.get())
                                .isEqualTo("Bearer storage-access-token");
                        assertThat(tokenRequests).hasValue(1);
                    });
        } finally {
            server.stop(0);
        }
    }

    private static void respond(
            com.sun.net.httpserver.HttpExchange exchange,
            int status,
            String responseBody
    ) throws IOException {
        byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length);
        try (var responseStream = exchange.getResponseBody()) {
            responseStream.write(response);
        }
    }
}
