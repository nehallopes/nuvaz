
package com.nuvaz;

// Spring annotation used to map HTTP GET requests to controller methods.
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that exposes a basic health-check style endpoint.
 *
 * <p>Provides a simple HTTP endpoint that allows clients and developers
 * to verify that the Nuvaz backend is reachable and responding to requests.</p>
 *
 * <p>This controller returns a plain-text welcome message and does not
 * interact with the database or any business service.</p>
 */
@RestController
public class HelloController {

    /**
     * Handles GET requests to the /api/hello endpoint.
     *
     * <p>Returns a welcome message that can be used to perform a basic
     * connectivity check against the Nuvaz backend.</p>
     *
     * @return welcome message confirming that the endpoint responded
     */
    @GetMapping("/api/hello")
    public String sayHello() {

        // Return a plain-text response to the requesting client.
        return "Welcome to Nuvaz Job Portal!";
    }
}
