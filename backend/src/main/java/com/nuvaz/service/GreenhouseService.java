
package com.nuvaz.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

@Service
public class GreenhouseService {

    private final RestClient restClient;

    public GreenhouseService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    public List<LiveJob> fetchJobs(String boardToken, String companyName) {

        List<LiveJob> jobs = new ArrayList<>();

        if (boardToken == null || boardToken.isBlank()) {
            return jobs;
        }

        try {
            JsonNode response = restClient.get()
                    .uri(
                        "https://boards-api.greenhouse.io/v1/boards/{token}/jobs?content=true",
                        boardToken
                    )
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.has("jobs")) {
                return jobs;
            }

            JsonNode jobList = response.get("jobs");

            for (JsonNode job : jobList) {

                String externalId = job.path("id").asText("");
                String title = job.path("title").asText("");
                String location = job.path("location")
                        .path("name").asText("");

                String jobUrl = job.path("absolute_url").asText("");
                String description = job.path("content").asText("");

                LiveJob liveJob = new LiveJob(
                        externalId,
                        "Greenhouse",
                        title,
                        companyName,
                        location,
                        null,
                        null,
                        description,
                        jobUrl,
                        jobUrl,
                        null
                );

                jobs.add(liveJob);
            }

        } catch (Exception exception) {
            System.err.println(
                    "Greenhouse request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        return jobs;
    }
}
