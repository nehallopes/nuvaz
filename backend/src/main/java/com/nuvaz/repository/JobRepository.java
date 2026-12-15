
package com.nuvaz.repository;

// Provides standard database operations through Spring Data JPA.
import org.springframework.data.jpa.repository.JpaRepository;

import com.nuvaz.Job;

/**
 * Repository interface responsible for database access operations
 * for Job entities.
 *
 * <p>Extends JpaRepository to inherit standard CRUD (Create, Read,
 * Update, Delete) and persistence operations without requiring
 * a manually implemented repository class.</p>
 *
 * <p>Spring Data JPA automatically generates the implementation
 * of this interface at application startup.</p>
 *
 * <p>Entity managed: Job</p>
 * <p>Primary key type: Long</p>
 */
public interface JobRepository extends JpaRepository<Job, Long> {

}
