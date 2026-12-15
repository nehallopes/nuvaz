
package com.nuvaz;

// Java HTTP client used to perform external HTTP requests.
import java.net.http.HttpClient;
import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.client.RestClient;

/**
 * Central configuration for HTTP communication and scheduled task execution.
 *
 * <p>Defines a shared RestClient.Builder bean that application services
 * can use to create HTTP clients for communicating with external systems.</p>
 *
 * <p>The underlying JDK HTTP client is configured with a connection timeout,
 * while the request factory defines a read timeout for HTTP responses.</p>
 *
 * <p>Scheduling is enabled through this configuration class so that
 * methods registered with Spring's scheduling annotations can execute
 * automatically.</p>
 */
@Configuration
@EnableScheduling
public class RestClientConfig {

    /**
     * Creates the shared RestClient builder used throughout the application.
     *
     * <p>The builder is configured with a JDK-based HTTP request factory.
     * This centralizes the HTTP client configuration and provides consistent
     * timeout behaviour to services that inject RestClient.Builder.</p>
     *
     * <p>The connection timeout limits how long the client waits to establish
     * a connection. The read timeout limits how long the client waits
     * for response data.</p>
     *
     * @return configured RestClient.Builder for application HTTP requests
     */
    @Bean
    public RestClient.Builder restClientBuilder() {

        /*
         * Create the underlying Java HTTP client.
         *
         * The connection timeout is set to three seconds to prevent
         * connection establishment from waiting indefinitely.
         */
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

        /*
         * Adapt the JDK HTTP client for Spring's HTTP request infrastructure.
         * This allows RestClient to use the configured Java HTTP client.
         */
        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        /*
         * Configure the read timeout.
         *
         * The client will wait up to eight seconds for response data
         * before the request is treated as timed out.
         */
        requestFactory.setReadTimeout(Duration.ofSeconds(8));

        /*
         * Return a RestClient builder using the configured request factory.
         *
         * Spring injects this builder into services that need to create
         * HTTP clients for external API communication.
         */
        return RestClient.builder()
                .requestFactory(requestFactory);
    }
}
