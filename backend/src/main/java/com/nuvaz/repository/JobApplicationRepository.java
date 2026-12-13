
package com.nuvaz.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nuvaz.JobApplication;

public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long> {
}
