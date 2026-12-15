
package com.nuvaz.repository;

// Spring Data JPA provides standard database operations through repository interfaces.
import org.springframework.data.jpa.repository.JpaRepository;

import com.nuvaz.JobApplication;

/**
 * Repository interface responsible for database access operations
 * for JobApplication entities.
 *
 * <p>Extends JpaRepository to inherit standard persistence operations
 * without requiring manual SQL queries or an implementation class.</p>
 *
 * <p>Spring Data JPA automatically provides the repository implementation
 * at runtime.</p>
 *
 * <p>Entity managed: JobApplication</p>
 * <p>Primary key type: Long</p>
 */
public interface JobApplicationRepository
        extends JpaRepository<JobApplication, Long> {
}
