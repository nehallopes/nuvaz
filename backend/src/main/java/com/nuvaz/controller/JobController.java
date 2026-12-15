
package com.nuvaz.controller;

// Java collection used to return multiple job records.
import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nuvaz.Job;
import com.nuvaz.service.JobService;

/**
 * REST controller responsible for managing job listing endpoints.
 *
 * <p>Provides HTTP endpoints for creating job listings, retrieving
 * all available jobs, and retrieving an individual job by its ID.</p>
 *
 * <p>Base endpoint: /api/jobs</p>
 *
 * <p>This controller handles HTTP communication and delegates
 * job-related business operations to {@link JobService}.</p>
 */
@CrossOrigin(origins = "http://localhost:5173") // Allows requests from the local React development server.
@RestController // Marks this class as a REST controller; return values are serialized into HTTP responses.
@RequestMapping("/api/jobs") // Defines the common URL prefix for all job-related endpoints.
public class JobController {

    /**
     * Service responsible for executing job-related business operations.
     *
     * <p>The controller delegates processing to this service instead
     * of implementing business logic directly.</p>
     */
    private final JobService jobService;

    /**
     * Constructor-based dependency injection.
     *
     * @param jobService service responsible for job listing operations
     */
    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    /**
     * Creates a new job listing.
     *
     * <p>Accepts job details in the HTTP request body as JSON.
     * Spring converts the JSON payload into a {@link Job} object,
     * which is then passed to the service layer for processing.</p>
     *
     * @param job job details submitted by the client
     * @return the job object returned by the service layer
     */
    @PostMapping // Handles POST requests sent to /api/jobs.
    public Job addJob(@RequestBody Job job) {
        return jobService.addJob(job); // Delegates job creation to the service layer.
    }

    /**
     * Retrieves all job listings.
     *
     * <p>Handles an HTTP GET request and delegates the retrieval
     * operation to the service layer.</p>
     *
     * @return a list containing the job records returned by the service
     */
    @GetMapping // Handles GET requests sent to /api/jobs.
    public List<Job> getAllJobs() {
        return jobService.getAllJobs(); // Retrieves the job listings through the service layer.
    }

    /**
     * Retrieves a specific job listing using its unique identifier.
     *
     * <p>The job ID is extracted from the URL path and passed
     * to the service layer.</p>
     *
     * @param id unique identifier of the requested job
     * @return the job record returned by the service layer
     */
    @GetMapping("/{id}") // Handles GET requests sent to /api/jobs/{id}.
    public Job getJobById(@PathVariable Long id) {
        return jobService.getJobById(id); // Delegates job lookup to the service layer.
    }
}
