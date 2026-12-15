
package com.nuvaz.service;

// Spring annotation used to register this class as a service component.
import org.springframework.stereotype.Service;

import com.nuvaz.JobApplication;
import com.nuvaz.repository.JobApplicationRepository;

/**
 * Service layer responsible for managing job application operations.
 *
 * <p>This class contains the business-service logic associated with
 * job applications and acts as an intermediary between the controller
 * and the data access layer.</p>
 *
 * <p>Database operations are delegated to JobApplicationRepository,
 * keeping persistence logic separate from the service layer.</p>
 */
@Service // Registers this class as a Spring-managed service component.
public class JobApplicationService {

    /**
     * Repository responsible for persisting and retrieving job application records.
     *
     * <p>Declared as final to ensure the repository dependency is assigned
     * during construction and cannot be reassigned afterward.</p>
     */
    private final JobApplicationRepository repository;

    /**
     * Constructs the service with its required repository dependency.
     *
     * <p>Spring automatically injects the repository implementation through
     * constructor-based dependency injection.</p>
     *
     * @param repository repository used to access job application data
     */
    public JobApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    /**
     * Creates a job application record by saving the supplied application.
     *
     * <p>Delegates the persistence operation to Spring Data JPA through
     * JobApplicationRepository. The repository handles the database
     * interaction and returns the saved entity.</p>
     *
     * @param application job application entity containing the data to save
     * @return the persisted job application, including database-generated values
     */
    public JobApplication apply(JobApplication application) {

        // Persist the application entity and return the saved result.
        return repository.save(application);
    }
}
