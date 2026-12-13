
package com.nuvaz.service;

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

@Service
public class LiveJobService {

    private final GreenhouseService greenhouseService;
    private final AshbyService ashbyService;
    private final LeverService leverService;
    private final StoredLiveJobRepository repository;

    private final AtomicBoolean refreshing = new AtomicBoolean(false);

    @Value("${nuvaz.jobs.greenhouse-boards:}")
    private List<String> greenhouseBoards;

    @Value("${nuvaz.jobs.ashby-boards:}")
    private List<String> ashbyBoards;

    @Value("${nuvaz.jobs.lever-boards:}")
    private List<String> leverBoards;

    public LiveJobService(
            GreenhouseService greenhouseService,
            AshbyService ashbyService,
            LeverService leverService,
            StoredLiveJobRepository repository) {

        this.greenhouseService = greenhouseService;
        this.ashbyService = ashbyService;
        this.leverService = leverService;
        this.repository = repository;
    }

    @PostConstruct
    public void warmCache() {
        refreshJobsAsync();
    }

    @Scheduled(fixedDelay = 1800000)
    public void scheduledRefresh() {
        refreshJobsAsync();
    }

    // Retrieve only the requested page from PostgreSQL.
    public Page<LiveJob> getLiveJobs(Pageable pageable) {

        return repository.findAll(pageable)
                .map(this::toLiveJob);
    }

    // Retain the existing method for compatibility.
    public List<LiveJob> getAllLiveJobs() {

        return repository.findAll()
                .stream()
                .map(this::toLiveJob)
                .toList();
    }

    private void refreshJobsAsync() {

        if (!refreshing.compareAndSet(false, true)) {
            return;
        }

        CompletableFuture<List<LiveJob>> greenhouseFuture =
                CompletableFuture.supplyAsync(this::getGreenhouseJobs)
                        .exceptionally(error -> List.of());

        CompletableFuture<List<LiveJob>> ashbyFuture =
                CompletableFuture.supplyAsync(this::getAshbyJobs)
                        .exceptionally(error -> List.of());

        CompletableFuture<List<LiveJob>> leverFuture =
                CompletableFuture.supplyAsync(this::getLeverJobs)
                        .exceptionally(error -> List.of());

        CompletableFuture.allOf(
                greenhouseFuture,
                ashbyFuture,
                leverFuture
        ).thenRun(() -> {

            List<LiveJob> updatedJobs = new ArrayList<>();

            addResults(updatedJobs, greenhouseFuture);
            addResults(updatedJobs, ashbyFuture);
            addResults(updatedJobs, leverFuture);

            saveJobsToDatabase(updatedJobs);

        }).whenComplete((result, error) -> {
            refreshing.set(false);
        });
    }

    private void saveJobsToDatabase(List<LiveJob> jobs) {

        for (LiveJob job : jobs) {

            if (job.getExternalId() == null ||
                    job.getExternalId().isBlank() ||
                    job.getSource() == null ||
                    job.getSource().isBlank()) {
                continue;
            }

            try {
                StoredLiveJob storedJob = repository
                        .findBySourceAndExternalId(
                                job.getSource(),
                                job.getExternalId()
                        )
                        .orElseGet(StoredLiveJob::new);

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

                repository.save(storedJob);

            } catch (Exception ignored) {
                // Continue saving other jobs.
            }
        }
    }

    private LiveJob toLiveJob(StoredLiveJob job) {

        return new LiveJob(
                job.getExternalId(),
                job.getSource(),
                job.getTitle(),
                job.getCompany(),
                job.getLocation(),
                job.getWorkplaceType(),
                job.getSalary(),
                job.getDescription(),
                job.getJobUrl(),
                job.getApplyUrl(),
                job.getPostedAt()
        );
    }

    private List<LiveJob> getGreenhouseJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String board : safeList(greenhouseBoards)) {
            try {
                String[] parts = board.split("=", 2);

                if (parts.length == 2) {
                    jobs.addAll(greenhouseService.fetchJobs(
                            parts[0].trim(), parts[1].trim()
                    ));
                }
            } catch (Exception ignored) {
                // Continue if a board fails.
            }
        }

        return jobs;
    }

    private List<LiveJob> getAshbyJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String board : safeList(ashbyBoards)) {
            try {
                String[] parts = board.split("=", 2);

                if (parts.length == 2) {
                    jobs.addAll(ashbyService.fetchJobs(
                            parts[0].trim(), parts[1].trim()
                    ));
                }
            } catch (Exception ignored) {
                // Continue if a board fails.
            }
        }

        return jobs;
    }

    private List<LiveJob> getLeverJobs() {

        List<LiveJob> jobs = new ArrayList<>();

        for (String board : safeList(leverBoards)) {
            try {
                String[] parts = board.split("=", 2);

                if (parts.length == 2) {
                    jobs.addAll(leverService.fetchJobs(
                            parts[0].trim(), parts[1].trim()
                    ));
                }
            } catch (Exception ignored) {
                // Continue if a board fails.
            }
        }

        return jobs;
    }

    private void addResults(
            List<LiveJob> destination,
            CompletableFuture<List<LiveJob>> future) {

        try {
            List<LiveJob> result = future.join();

            if (result != null) {
                destination.addAll(result);
            }
        } catch (Exception ignored) {
            // Keep results from other providers.
        }
    }

    private List<String> safeList(List<String> boards) {
        return boards == null ? List.of() : boards;
    }
}
