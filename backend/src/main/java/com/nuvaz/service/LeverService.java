
package com.nuvaz.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

@Service
public class LeverService {

    private final RestClient restClient;

    public LeverService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public List<LiveJob> fetchJobs(String siteName, String companyName) {

        List<LiveJob> jobs = new ArrayList<>();

        if (siteName == null || siteName.isBlank()) {
            return jobs;
        }

        try {
            JsonNode response = restClient.get()
                    .uri(
                        "https://api.lever.co/v0/postings/{siteName}?mode=json",
                        siteName
                    )
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.isArray()) {
                return jobs;
            }

            for (JsonNode job : response) {

                String externalId = job.path("id").asText("");
                String title = job.path("text").asText("");

                JsonNode categories = job.path("categories");

                String location =
                        categories.path("location").asText("");

                String workplaceType =
                        job.path("workplaceType").asText("");

                String description =
                        job.path("description").asText("");

                String jobUrl =
                        job.path("hostedUrl").asText("");

                String applyUrl =
                        job.path("applyUrl").asText("");

                String postedAt =
                        job.path("createdAt").asText("");

                String salary =
                        job.path("salaryDescription").asText("");

                LiveJob liveJob = new LiveJob(
                        externalId,
                        "Lever",
                        title,
                        companyName,
                        location,
                        workplaceType,
                        salary,
                        description,
                        jobUrl,
                        applyUrl.isBlank() ? jobUrl : applyUrl,
                        postedAt
                );

                jobs.add(liveJob);
            }

        } catch (Exception exception) {
            System.err.println(
                    "Lever request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        return jobs;
    }
}
