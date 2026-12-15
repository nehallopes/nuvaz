
package com.nuvaz.service;

// Collections used to aggregate job listings from multiple providers.
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.nuvaz.dto.LiveJob;
import com.nuvaz.entity.StoredLiveJob;
import com.nuvaz.repository.StoredLiveJobRepository;

import jakarta.annotation.PostConstruct;

/**
 * Central service responsible for coordinating Nuvaz's external job
 * provider integrations and managing the lifecycle of retrieved job listings.
 *
 * <p>This service coordinates multiple provider-specific services,
 * collects their results concurrently, converts the retrieved data
 * into the application's persistence model, and stores the records
 * in PostgreSQL.</p>
 *
 * <p>It also provides methods for retrieving, searching, and paginating
 * stored live-job records.</p>
 *
 * <p>Provider requests are executed asynchronously so that one external
 * platform does not need to finish before requests to other platforms
 * can begin. Individual provider failures are isolated to preserve
 * successful results from other integrations.</p>
 */
@Service
public class LiveJobService {

    /*
     * Provider-specific services.
     *
     * Each service is responsible for communicating with one external
     * recruitment platform and converting its response into LiveJob DTOs.
     */
    private final GreenhouseService greenhouseService;
    private final AshbyService ashbyService;
    private final LeverService leverService;
    private final SmartRecruitersService smartRecruitersService;
    private final WorkableService workableService;
    private final RecruiteeService recruiteeService;
    private final PersonioService personioService;
    private final TeamtailorService teamtailorService;
    private final BreezyService breezyService;
    private final RipplingService ripplingService;

    /**
     * Repository responsible for reading and writing persisted live-job records.
     */
    private final StoredLiveJobRepository repository;

    /**
     * Indicates whether a provider refresh operation is currently running.
     *
     * <p>AtomicBoolean provides thread-safe state changes when refresh
     * operations may be triggered by application startup or scheduling.</p>
     */
    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    /*
     * Provider configuration.
     *
     * Each property contains a list of configured companies or job boards.
     * The values are supplied through application.properties or another
     * supported Spring configuration source.
     */

    /** Configured Greenhouse boards in Display Company Name=board-token format. */
    @Value("${nuvaz.jobs.greenhouse-boards:}")
    private List<String> greenhouseBoards;

    /** Configured Ashby boards in Display Company Name=board-name format. */
    @Value("${nuvaz.jobs.ashby-boards:}")
    private List<String> ashbyBoards;

    /** Configured Lever sites in Display Company Name=site-name format. */
    @Value("${nuvaz.jobs.lever-boards:}")
    private List<String> leverBoards;

    /** Configured SmartRecruiters companies. */
    @Value("${nuvaz.jobs.smartrecruiters-companies:}")
    private List<String> smartRecruitersCompanies;

    /** Configured Workable companies. */
    @Value("${nuvaz.jobs.workable-companies:}")
    private List<String> workableCompanies;

    /** Configured Recruitee companies. */
    @Value("${nuvaz.jobs.recruitee-companies:}")
    private List<String> recruiteeCompanies;

    /** Configured Personio companies. */
    @Value("${nuvaz.jobs.personio-companies:}")
    private List<String> personioCompanies;

    /** Configured Teamtailor companies. */
    @Value("${nuvaz.jobs.teamtailor-companies:}")
    private List<String> teamtailorCompanies;

    /** Configured Breezy HR companies. */
    @Value("${nuvaz.jobs.breezy-companies:}")
    private List<String> breezyCompanies;

    /** Configured Rippling companies. */
    @Value("${nuvaz.jobs.rippling-companies:}")
    private List<String> ripplingCompanies;

    /**
     * Constructs the central live-job service with all provider services
     * and the persistence repository required for job ingestion.
     *
     * <p>Spring injects these dependencies through constructor-based
     * dependency injection. This makes the service's dependencies explicit
     * and supports isolated unit testing.</p>
     *
     * @param greenhouseService Greenhouse job-board integration
     * @param ashbyService Ashby job-board integration
     * @param leverService Lever job-posting integration
     * @param smartRecruitersService SmartRecruiters integration
     * @param workableService Workable integration
     * @param recruiteeService Recruitee integration
     * @param personioService Personio integration
     * @param teamtailorService Teamtailor integration
     * @param breezyService Breezy HR integration
     * @param ripplingService Rippling integration
     * @param repository repository used to persist and retrieve live jobs
     */
    public LiveJobService(
            GreenhouseService greenhouseService,
            AshbyService ashbyService,
            LeverService leverService,
            SmartRecruitersService smartRecruitersService,
            WorkableService workableService,
            RecruiteeService recruiteeService,
            PersonioService personioService,
            TeamtailorService teamtailorService,
            BreezyService breezyService,
            RipplingService ripplingService,
            StoredLiveJobRepository repository) {

        this.greenhouseService = greenhouseService;
        this.ashbyService = ashbyService;
        this.leverService = leverService;
        this.smartRecruitersService = smartRecruitersService;
        this.workableService = workableService;
        this.recruiteeService = recruiteeService;
        this.personioService = personioService;
        this.teamtailorService = teamtailorService;
        this.breezyService = breezyService;
        this.ripplingService = ripplingService;
        this.repository = repository;
    }

    /**
     * Initiates the initial job refresh after Spring has constructed
     * and initialized this service.
     *
     * <p>@PostConstruct ensures the method is invoked during application
     * startup after dependency injection has completed.</p>
     *
     * <p>The refresh itself is initiated asynchronously so the startup
     * lifecycle does not need to wait for every external provider request
     * to finish.</p>
     */
    @PostConstruct
    public void warmCache() {
        refreshJobsAsync();
    }

    /**
     * Triggers periodic synchronization of configured external job boards.
     *
     * <p>Spring invokes this method after a fixed delay of 30 minutes
     * following the completion of the previous scheduled invocation.</p>
     *
     * <p>The refresh guard prevents a new refresh from starting while
     * another refresh operation is still active.</p>
     */
    @Scheduled(fixedDelay = 1800000)
    public void scheduledRefresh() {
        refreshJobsAsync();
    }

    /**
     * Retrieves a specific page of stored live-job records.
     *
     * <p>Pagination and sorting are delegated to Spring Data JPA.
     * Each persisted entity is converted into the LiveJob DTO expected
     * by the application layer.</p>
     *
     * @param pageable pagination and sorting configuration
     * @return page of standardized live-job DTOs
     */
    public Page<LiveJob> getLiveJobs(Pageable pageable) {

        // Retrieve only the requested page from PostgreSQL and map each entity.
        return repository.findAll(pageable).map(this::toLiveJob);
    }

    /**
     * Retrieves all stored live-job records.
     *
     * <p>This method is retained for compatibility with existing callers
     * that require a complete list rather than a paginated response.</p>
     *
     * @return list containing all stored live-job DTOs
     */
    public List<LiveJob> getAllLiveJobs() {

        // Retrieve all persisted records and convert them into DTOs.
        return repository.findAll().stream().map(this::toLiveJob).toList();
    }

    /**
     * Coordinates an asynchronous refresh across all configured providers.
     *
     * <p>Each provider collection is retrieved independently through
     * a CompletableFuture. The provider requests can execute concurrently,
     * reducing the time required to collect listings from multiple platforms.</p>
     *
     * <p>Once all provider futures have completed, their results are
     * aggregated and passed to the database persistence operation.</p>
     *
     * <p>An atomic refresh guard prevents overlapping refresh cycles.
     * The guard is released when the overall asynchronous workflow completes.</p>
     */
    private void refreshJobsAsync() {

        /*
         * Atomically acquire the refresh guard.
         *
         * compareAndSet changes the flag from false to true only if
         * no other refresh operation has already acquired it.
         * If a refresh is already running, this invocation exits.
         */
        if (!refreshing.compareAndSet(false, true)) return;

        /*
         * Start one asynchronous task for each configured provider.
         *
         * Each task invokes its corresponding provider aggregation method.
         * CompletableFuture allows these independent operations to execute
         * concurrently rather than sequentially.
         */
        List<CompletableFuture<List<LiveJob>>> futures = List.of(
                async(this::getGreenhouseJobs),
                async(this::getAshbyJobs),
                async(this::getLeverJobs),
                async(this::getSmartRecruitersJobs),
                async(this::getWorkableJobs),
                async(this::getRecruiteeJobs),
                async(this::getPersonioJobs),
                async(this::getTeamtailorJobs),
                async(this::getBreezyJobs),
                async(this::getRipplingJobs)
        );

        /*
         * Wait for all provider futures to complete before aggregating results.
         *
         * allOf creates a combined future that completes after every
         * supplied future has completed.
         */
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                .thenRun(() -> {

                    // Temporary collection containing results from all providers.
                    List<LiveJob> updatedJobs = new ArrayList<>();

                    /*
                     * Collect the completed provider results.
                     * addResults also protects this aggregation step from
                     * individual future failures.
                     */
                    for (CompletableFuture<List<LiveJob>> future : futures) {
                        addResults(updatedJobs, future);
                    }

                    // Persist the aggregated job listings in PostgreSQL.
                    saveJobsToDatabase(updatedJobs);
                })

                /*
                 * Release the refresh guard when the asynchronous workflow
                 * completes, whether it succeeds or completes exceptionally.
                 */
                .whenComplete((result, error) -> refreshing.set(false));
    }

    /**
     * Executes a provider retrieval operation asynchronously.
     *
     * <p>CompletableFuture.supplyAsync schedules the supplied operation
     * for asynchronous execution. If the operation completes exceptionally,
     * exceptionally provides an empty list as its fallback result.</p>
     *
     * @param supplier operation that retrieves a provider's job listings
     * @return future containing the retrieved jobs or an empty list on failure
     */
    private CompletableFuture<List<LiveJob>> async(
            java.util.function.Supplier<List<LiveJob>> supplier) {

        return CompletableFuture.supplyAsync(supplier)

                // Isolate provider failures so they do not prevent other results from being used.
                .exceptionally(error -> List.of());
    }

    /**
     * Saves retrieved job listings to the database using an upsert-style workflow.
     *
     * <p>Each job is identified by its provider source and external identifier.
     * If a matching record exists, its fields are updated. Otherwise,
     * a new StoredLiveJob entity is created.</p>
     *
     * <p>This approach allows repeated refreshes to update existing listings
     * instead of creating a new database record for every refresh.</p>
     *
     * <p>Records without a valid external identifier or provider source
     * are skipped because those values are required to identify a listing.</p>
     *
     * @param jobs aggregated job listings retrieved from external providers
     */
    private void saveJobsToDatabase(List<LiveJob> jobs) {

        // Process each provider listing independently.
        for (LiveJob job : jobs) {

            /*
             * Reject records without the two identifying values.
             * The source and external ID together identify a provider listing.
             */
            if (job.getExternalId() == null || job.getExternalId().isBlank()
                    || job.getSource() == null || job.getSource().isBlank()) continue;

            try {

                /*
                 * Look for an existing record using the provider and external ID.
                 *
                 * If a record exists, update that entity.
                 * Otherwise, create a new StoredLiveJob instance.
                 */
                StoredLiveJob storedJob = repository
                        .findBySourceAndExternalId(job.getSource(), job.getExternalId())
                        .orElseGet(StoredLiveJob::new);

                /*
                 * Copy the normalized DTO values into the persistence entity.
                 *
                 * This keeps the external provider DTO separate from the
                 * JPA entity used to represent database records.
                 */
                storedJob.setExternalId(job.getExternalId());
                storedJob.setSource(job.getSource());
                storedJob.setTitle(job.getTitle());
                storedJob.setCompany(job.getCompany());
                storedJob.setLocation(job.getLocation());
                storedJob.setWorkplaceType(job.getWorkplaceType());
                storedJob.setSalary(job.getSalary());
                storedJob.setDescription(job.getDescription());
                storedJob.setJobUrl(job.getJobUrl());
                storedJob.setApplyUrl(job.getApplyUrl());
                storedJob.setPostedAt(job.getPostedAt());

                // Persist the new or updated job record.
                repository.save(storedJob);

            } catch (Exception ex) {

                /*
                 * Handle a persistence failure for the current listing.
                 * Processing can continue with subsequent jobs rather
                 * than stopping the entire save operation.
                 */
                System.err.println("Could not save " + job.getSource() + " job "
                        + job.getExternalId() + ": " + ex.getMessage());
            }
        }
    }

    /**
     * Converts a persisted StoredLiveJob entity into the LiveJob DTO.
     *
     * <p>This mapping keeps database-specific persistence details out
     * of the response model used by the application.</p>
     *
     * @param job persisted live-job entity
     * @return standardized LiveJob DTO containing the entity's values
     */
    private LiveJob toLiveJob(StoredLiveJob job) {

        return new LiveJob(job.getExternalId(), job.getSource(), job.getTitle(),
                job.getCompany(), job.getLocation(), job.getWorkplaceType(),
                job.getSalary(), job.getDescription(), job.getJobUrl(),
                job.getApplyUrl(), job.getPostedAt());
    }

    /**
     * Retrieves job listings from all configured Greenhouse boards.
     *
     * <p>Each configuration entry is parsed into a display company name
     * and a Greenhouse board token before being passed to GreenhouseService.</p>
     *
     * @return aggregated Greenhouse job listings
     */
    private List<LiveJob> getGreenhouseJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(greenhouseBoards)) {

            // Extract the configured company name and board token.
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(greenhouseService.fetchJobs(parts[0], parts[1]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Ashby boards.
     *
     * @return aggregated Ashby job listings
     */
    private List<LiveJob> getAshbyJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(ashbyBoards)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(ashbyService.fetchJobs(parts[0], parts[1]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Lever posting sites.
     *
     * @return aggregated Lever job listings
     */
    private List<LiveJob> getLeverJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(leverBoards)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(leverService.fetchJobs(parts[0], parts[1]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured SmartRecruiters companies.
     *
     * @return aggregated SmartRecruiters job listings
     */
    private List<LiveJob> getSmartRecruitersJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(smartRecruitersCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                // SmartRecruiters expects the company identifier before the display name.
                jobs.addAll(smartRecruitersService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Workable companies.
     *
     * @return aggregated Workable job listings
     */
    private List<LiveJob> getWorkableJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(workableCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(workableService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Recruitee companies.
     *
     * @return aggregated Recruitee job listings
     */
    private List<LiveJob> getRecruiteeJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(recruiteeCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(recruiteeService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Personio companies.
     *
     * @return aggregated Personio job listings
     */
    private List<LiveJob> getPersonioJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(personioCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(personioService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Teamtailor companies.
     *
     * @return aggregated Teamtailor job listings
     */
    private List<LiveJob> getTeamtailorJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(teamtailorCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(teamtailorService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Breezy HR companies.
     *
     * @return aggregated Breezy HR job listings
     */
    private List<LiveJob> getBreezyJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(breezyCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(breezyService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Retrieves job listings from all configured Rippling companies.
     *
     * @return aggregated Rippling job listings
     */
    private List<LiveJob> getRipplingJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String entry : safeList(ripplingCompanies)) {
            String[] parts = split(entry);

            if (parts != null) {
                jobs.addAll(ripplingService.fetchJobs(parts[1], parts[0]));
            }
        }

        return jobs;
    }

    /**
     * Parses a provider configuration entry into its two components.
     *
     * <p>Expected format:</p>
     *
     * <pre>
     * Display Company Name=provider-identifier
     * </pre>
     *
     * <p>The split limit of two preserves additional equals signs
     * inside the provider identifier, if present.</p>
     *
     * <p>Invalid entries are rejected when they are null, do not contain
     * the expected separator, or have a blank component.</p>
     *
     * @param entry raw provider configuration entry
     * @return a two-element array containing the trimmed company name
     *         and provider identifier, or null when the entry is invalid
     */
    private String[] split(String entry) {

        if (entry == null) return null;

        // Split only at the first equals sign into company name and identifier.
        String[] parts = entry.split("=", 2);

        // Reject malformed entries before passing values to provider services.
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) return null;

        // Remove surrounding whitespace from both configuration values.
        return new String[] { parts[0].trim(), parts[1].trim() };
    }

    /**
     * Adds the completed result of a provider future to the destination list.
     *
     * <p>Any exception encountered while retrieving the future result
     * is isolated so that successful results from other providers
     * can still be retained.</p>
     *
     * @param destination collection receiving the provider results
     * @param future completed or completing provider result
     */
    private void addResults(List<LiveJob> destination,
            CompletableFuture<List<LiveJob>> future) {

        try {

            // Retrieve the completed provider result.
            List<LiveJob> result = future.join();

            // Append available listings to the combined collection.
            if (result != null) destination.addAll(result);

        } catch (Exception ignored) {

            // Keep successful results from other providers.
        }
    }

    /**
     * Returns a safe configuration list for provider iteration.
     *
     * <p>Converts a null configuration value into an immutable empty list,
     * avoiding null checks in every provider aggregation method.</p>
     *
     * @param values configured provider entries
     * @return the supplied list or an empty list when the value is null
     */
    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    /**
     * Searches persisted live-job records using the supplied filters.
     *
     * <p>Search execution is delegated to the repository, which applies
     * the filters and pagination at the database level. Null filter
     * values are normalized before being passed to the repository.</p>
     *
     * <p>The resulting entities are converted into LiveJob DTOs while
     * preserving the page metadata.</p>
     *
     * @param pageable pagination and sorting configuration
     * @param keyword general keyword filter
     * @param company company-name filter
     * @param location job-location filter
     * @param source provider-source filter
     * @param workplaceType workplace arrangement filter
     * @return page of matching live-job DTOs
     */
    public Page<LiveJob> searchLiveJobs(
        Pageable pageable,
        String keyword,
        String company,
        String location,
        String source,
        String workplaceType) {

        /*
         * Normalize filter inputs before querying the repository.
         * Empty strings are used for unspecified filters according
         * to the repository query's filtering conditions.
         */
        return repository.searchJobs(
                safeText(keyword),
                safeText(company),
                safeText(location),
                safeText(source),
                safeText(workplaceType),
                pageable
        ).map(this::toLiveJob);
    }

    /**
     * Normalizes an optional text filter.
     *
     * <p>Null values are converted to empty strings, and surrounding
     * whitespace is removed. This allows repository search conditions
     * to handle unspecified filters consistently.</p>
     *
     * @param value input filter value
     * @return trimmed text or an empty string when the input is null
     */
    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }
}
