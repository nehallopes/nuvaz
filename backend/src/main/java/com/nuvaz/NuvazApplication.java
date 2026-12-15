
package com.nuvaz;

// Spring Boot launcher used to start the application.
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Nuvaz Spring Boot application.
 *
 * <p>This class bootstraps the backend application and initializes
 * the Spring application context.</p>
 *
 * <p>The Spring Boot application context manages the creation,
 * configuration, and lifecycle of application components, including
 * controllers, services, repositories, and other registered beans.</p>
 *
 * <p>Spring Boot's auto-configuration and component scanning capabilities
 * are enabled through the @SpringBootApplication annotation.</p>
 */
@SpringBootApplication
public class NuvazApplication {

    /**
     * Starts the Nuvaz backend application.
     *
     * <p>The SpringApplication.run method initializes Spring Boot,
     * creates the application context, configures the embedded web server,
     * and makes the application's configured endpoints available.</p>
     *
     * @param args command-line arguments supplied when starting the application
     */
    public static void main(String[] args) {

        // Bootstrap the Spring Boot application using its main configuration class.
        SpringApplication.run(NuvazApplication.class, args);
    }

}
