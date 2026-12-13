
package com.nuvaz.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

@Service
public class AshbyService {

    private final RestClient restClient;

    public AshbyService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public List<LiveJob> fetchJobs(String boardName, String companyName) {

        List<LiveJob> jobs = new ArrayList<>();

        if (boardName == null || boardName.isBlank()) {
            return jobs;
        }

        try {
            JsonNode response = restClient.get()
                    .uri(
                        "https://api.ashbyhq.com/posting-api/job-board/{boardName}?includeCompensation=true",
                        boardName
                    )
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.has("jobs")) {
                return jobs;
            }

            JsonNode jobList = response.get("jobs");

            for (JsonNode job : jobList) {

                // Only include publicly listed jobs.
                if (!job.path("isListed").asBoolean(false)) {
                    continue;
                }

                String externalId = job.path("id").asText("");
                String title = job.path("title").asText("");

                String location = job.path("locationName").asText("");

                String workplaceType =
                        job.path("workplaceType").asText("");

                String description =
                        job.path("descriptionHtml").asText("");

                String jobUrl = job.path("jobUrl").asText("");
                String applyUrl = job.path("applyUrl").asText("");

                String postedAt =
                        job.path("publishedAt").asText("");

                LiveJob liveJob = new LiveJob(
                        externalId,
                        "Ashby",
                        title,
                        companyName,
                        location,
                        workplaceType,
                        null,
                        description,
                        jobUrl,
                        applyUrl.isBlank() ? jobUrl : applyUrl,
                        postedAt
                );

                jobs.add(liveJob);
            }

        } catch (Exception exception) {
            System.err.println(
                    "Ashby request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        return jobs;
    }
}

