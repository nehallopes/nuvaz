
package com.nuvaz.service;

// List is used as the return type when retrieving multiple job records.
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nuvaz.Job;
import com.nuvaz.repository.JobRepository;

/**
 * Service layer responsible for managing Nuvaz job records.
 *
 * <p>Provides operations for creating job records, retrieving all
 * available records, and finding an individual job by its database ID.</p>
 *
 * <p>Delegates database access to JobRepository, keeping persistence
 * responsibilities separate from the application's service logic.</p>
 */
@Service
public class JobService {

    /**
     * Repository responsible for database operations on Job entities.
     *
     * <p>Declared as final so the dependency is assigned through the
     * constructor and cannot be reassigned afterward.</p>
     */
    private final JobRepository jobRepository;

    /**
     * Constructs the service with its required repository dependency.
     *
     * <p>Spring injects the repository implementation automatically
     * through constructor-based dependency injection.</p>
     *
     * @param jobRepository repository used to access job records
     */
    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    /**
     * Creates a new job record in the database.
     *
     * <p>Delegates the persistence operation to Spring Data JPA.
     * The saved entity is returned, including any database-generated
     * values such as its primary key.</p>
     *
     * @param job job entity containing the information to save
     * @return the persisted job entity
     */
    public Job addJob(Job job) {

        // Save the supplied job entity through the repository.
        return jobRepository.save(job);
    }

    /**
     * Retrieves all job records currently stored in the database.
     *
     * <p>Uses the repository's built-in findAll operation to retrieve
     * the available Job entities.</p>
     *
     * @return list containing all retrieved job records
     */
    public List<Job> getAllJobs() {

        // Retrieve all job records through Spring Data JPA.
        return jobRepository.findAll();
    }

    /**
     * Retrieves an individual job using its database primary key.
     *
     * <p>If a matching record exists, it is returned to the caller.
     * If no record is found, a NOT_FOUND response exception is thrown,
     * allowing the API layer to return an HTTP 404 response.</p>
     *
     * @param id database identifier of the requested job
     * @return the matching job entity
     * @throws ResponseStatusException when no job exists with the supplied ID
     */
    public Job getJobById(Long id) {

        /*
         * findById returns an Optional because the requested record
         * may or may not exist.
         *
         * orElseThrow converts the missing-record case into an HTTP 404
         * response instead of returning null.
         */
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Job not found"));
    }
}
