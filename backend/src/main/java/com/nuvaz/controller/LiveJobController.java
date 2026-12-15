
package com.nuvaz.controller;

// Spring Data pagination and sorting classes.
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nuvaz.dto.LiveJob;
import com.nuvaz.service.LiveJobService;

/**
 * REST controller responsible for exposing live job discovery endpoints.
 *
 * <p>Provides a paginated and filterable collection of job listings
 * through a single HTTP GET endpoint.</p>
 *
 * <p>Clients can search jobs using keywords and filter results by
 * company, location, workplace type, and job source. Results can
 * also be sorted according to supported sorting options.</p>
 *
 * <p>Base endpoint: /api/jobs/live</p>
 *
 * <p>This controller handles HTTP request parameters and pagination
 * configuration. Job search and retrieval logic is delegated to
 * {@link LiveJobService}.</p>
 */
@RestController // Exposes this class as a REST controller and serializes returned objects into HTTP responses.
@RequestMapping("/api/jobs/live") // Defines the base URL for live job discovery endpoints.
@CrossOrigin(origins = "http://localhost:5173") // Allows requests from the local React development server.
public class LiveJobController {

    /**
     * Service responsible for searching and retrieving live job listings.
     */
    private final LiveJobService liveJobService;

    /**
     * Constructor-based dependency injection.
     *
     * @param liveJobService service responsible for live job search operations
     */
    public LiveJobController(LiveJobService liveJobService) {
        this.liveJobService = liveJobService;
    }

    /**
     * Retrieves a paginated collection of live job listings.
     *
     * <p>Supports optional search and filter parameters, including
     * keyword, company, location, workplace type, and source.</p>
     *
     * <p>Pagination and sorting parameters are normalized before
     * being passed to the service layer.</p>
     *
     * @param page requested page index; defaults to 0
     * @param size requested number of records per page; defaults to 20
     * @param keyword optional keyword used for job searching
     * @param company optional company name filter
     * @param location optional job location filter
     * @param workplaceType optional workplace arrangement filter
     * @param source optional job source filter
     * @param sortBy requested sorting option; defaults to newest
     * @return a page containing the matching live job listings
     */
    @GetMapping // Handles HTTP GET requests sent to /api/jobs/live.
    public Page<LiveJob> getLiveJobs(

            // Pagination parameters supplied through the request URL.
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,

            // Optional search and filtering parameters.
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "") String company,
            @RequestParam(defaultValue = "") String location,
            @RequestParam(defaultValue = "") String workplaceType,
            @RequestParam(defaultValue = "") String source,

            // Sorting option requested by the frontend.
            @RequestParam(defaultValue = "newest") String sortBy) {

        /*
         * Normalize pagination values to prevent invalid page requests
         * and excessively large page sizes.
         *
         * Page indexes cannot be negative.
         * Page sizes must be between 1 and 100.
         */
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));

        /*
         * Whitelist supported sorting options.
         *
         * Only predefined database fields can be used for sorting.
         * This prevents arbitrary field names from being passed
         * directly into the sorting configuration.
         */
        Sort sort = switch (sortBy.toLowerCase()) {

            // Displays the oldest job postings first.
            case "oldest" -> Sort.by(Sort.Direction.ASC, "postedAt");

            // Sorts job listings alphabetically by job title.
            case "title" -> Sort.by(Sort.Direction.ASC, "title");

            // Sorts job listings alphabetically by company name.
            case "company" -> Sort.by(Sort.Direction.ASC, "company");

            // Default behavior: displays the newest records first.
            default -> Sort.by(Sort.Direction.DESC, "id");
        };

        /*
         * Creates the pagination request using the validated page number,
         * validated page size, and selected sorting configuration.
         *
         * The resulting Pageable object is passed to the service layer.
         */
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        /*
         * Delegates job searching and filtering to LiveJobService.
         *
         * The service receives the pagination configuration and all
         * supported filter values, then returns the matching results.
         */
        return liveJobService.searchLiveJobs(
                pageable, keyword, company, location, source, workplaceType
        );
    }
}
