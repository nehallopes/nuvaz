
package com.nuvaz.repository;

// Represents a database lookup that may or may not return a matching record.
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.nuvaz.entity.StoredLiveJob;

/**
 * Repository responsible for database access operations for StoredLiveJob entities.
 *
 * <p>Provides standard persistence operations through JpaRepository,
 * along with custom methods for identifying existing external jobs
 * and searching stored job listings.</p>
 *
 * <p>This repository works with the "live_jobs" database table through
 * the StoredLiveJob JPA entity.</p>
 *
 * <p>Entity managed: StoredLiveJob</p>
 * <p>Primary key type: Long</p>
 */
public interface StoredLiveJobRepository extends JpaRepository<StoredLiveJob, Long> {

    /**
     * Finds a stored job using its external provider and external job identifier.
     *
     * <p>The combination of source and externalId identifies a job
     * from a particular external provider.</p>
     *
     * <p>Optional is returned because a matching record may not exist.
     * This allows the calling service to handle both existing and
     * previously unseen external job listings.</p>
     *
     * @param source name of the external job provider
     * @param externalId identifier assigned to the job by that provider
     * @return an Optional containing the matching job, or empty if no match exists
     */
    Optional<StoredLiveJob> findBySourceAndExternalId(String source, String externalId);

    /**
     * Searches stored live job listings using optional keyword and filter criteria.
     *
     * <p>The query searches job fields directly in the database before
     * pagination is applied. This ensures that matching records can be
     * retrieved from later pages rather than searching only within an
     * already-loaded page.</p>
     *
     * <p>Supported search criteria:</p>
     * <ul>
     *     <li>Keyword: searches title, company, location, description,
     *         workplace type, and source.</li>
     *     <li>Company: partial, case-insensitive company-name match.</li>
     *     <li>Location: partial, case-insensitive location match.</li>
     *     <li>Source: exact, case-insensitive provider match.</li>
     *     <li>Workplace type: partial, case-insensitive match.</li>
     * </ul>
     *
     * <p>An empty filter value disables that particular filter.</p>
     *
     * @param keyword optional search term applied across multiple job fields
     * @param company optional company-name filter
     * @param location optional job-location filter
     * @param source optional external-provider filter
     * @param workplaceType optional workplace-arrangement filter
     * @param pageable pagination and sorting configuration
     * @return a page containing matching stored job records
     */
    @Query("""
        select job from StoredLiveJob job
        where (:keyword = '' or
            lower(coalesce(job.title, '')) like lower(concat('%', :keyword, '%')) or
            lower(coalesce(job.company, '')) like lower(concat('%', :keyword, '%')) or
            lower(coalesce(job.location, '')) like lower(concat('%', :keyword, '%')) or
            lower(coalesce(job.description, '')) like lower(concat('%', :keyword, '%')) or
            lower(coalesce(job.workplaceType, '')) like lower(concat('%', :keyword, '%')) or
            lower(coalesce(job.source, '')) like lower(concat('%', :keyword, '%')))
        and (:company = '' or lower(coalesce(job.company, '')) like lower(concat('%', :company, '%')))
        and (:location = '' or lower(coalesce(job.location, '')) like lower(concat('%', :location, '%')))
        and (:source = '' or lower(coalesce(job.source, '')) = lower(:source))
        and (:workplaceType = '' or lower(coalesce(job.workplaceType, '')) like lower(concat('%', :workplaceType, '%')))
        """)
    Page<StoredLiveJob> searchJobs(

        // Optional keyword searched across the supported job fields.
        @Param("keyword") String keyword,

        // Optional company-name filter.
        @Param("company") String company,

        // Optional location filter.
        @Param("location") String location,

        // Optional external job-provider filter.
        @Param("source") String source,

        // Optional workplace-arrangement filter.
        @Param("workplaceType") String workplaceType,

        // Supplies the requested page number, page size, and sorting configuration.
        Pageable pageable
    );
}
