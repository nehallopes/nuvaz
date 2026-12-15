
package com.nuvaz.controller;

// Spring MVC annotations used to expose REST endpoints and handle HTTP requests.
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nuvaz.JobApplication;
import com.nuvaz.service.JobApplicationService;

/**
 * REST controller responsible for handling job application requests.
 *
 * <p>This controller acts as the entry point for application-related
 * HTTP requests. It receives application data from the frontend and
 * delegates business operations to {@link JobApplicationService}.</p>
 *
 * <p>Base endpoint: /api/applications</p>
 *
 * <p>Business logic is intentionally kept in the service layer to
 * maintain separation of responsibilities.</p>
 */
@CrossOrigin(origins = "http://localhost:5173") // Allows the local React frontend to access this controller.
@RestController // Identifies this class as a REST controller; return values are serialized into HTTP responses.
@RequestMapping("/api/applications") // Defines the common URL prefix for all endpoints in this controller.
public class JobApplicationController {

    /**
     * Service responsible for processing job application operations.
     *
     * <p>Declared as final so the dependency cannot be reassigned
     * after the controller has been constructed.</p>
     */
    private final JobApplicationService service;

    /**
     * Constructor-based dependency injection.
     *
     * @param service the service responsible for job application business logic
     */
    public JobApplicationController(JobApplicationService service) {
        this.service = service;
    }

    /**
     * Receives a new job application submission.
     *
     * <p>Spring converts the incoming JSON request body into a
     * {@link JobApplication} object and passes it to this method.
     * The service layer then processes the application and returns
     * the resulting JobApplication object.</p>
     *
     * @param application job application data received from the frontend
     * @return the job application returned by the service layer
     */
    @PostMapping // Handles HTTP POST requests sent to /api/applications.
    public JobApplication apply(@RequestBody JobApplication application) {
        return service.apply(application); // Delegates application processing to the service layer.
    }
}
