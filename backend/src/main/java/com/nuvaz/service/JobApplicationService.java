
package com.nuvaz.service;

import org.springframework.stereotype.Service;

import com.nuvaz.JobApplication;
import com.nuvaz.repository.JobApplicationRepository;

@Service
public class JobApplicationService {

    private final JobApplicationRepository repository;

    public JobApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    public JobApplication apply(JobApplication application) {
        return repository.save(application);
    }
}
