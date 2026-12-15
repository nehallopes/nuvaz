
package com.nuvaz.service;

// Java collection classes used to store retrieved job listings.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job listings
 * from Greenhouse job boards.
 *
 * <p>Communicates with Greenhouse's public Job Board API, extracts
 * job information from the JSON response, and converts each listing
 * into Nuvaz's standardized {@link LiveJob} DTO.</p>
 *
 * <p>The board token identifies the company's Greenhouse job board.
 * The company name is supplied by the caller and associated with
 * each retrieved listing.</p>
 *
 * <p>This service handles external API communication, JSON parsing,
 * and data mapping. It does not directly persist job listings
 * in the database.</p>
 *
 * <p>External API:
 * https://boards-api.greenhouse.io/v1/boards/{token}/jobs?content=true</p>
 */
@Service // Registers GreenhouseService as a Spring-managed service component.
public class GreenhouseService {

    /**
     * HTTP client used to send requests to Greenhouse's public API.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using an injected RestClient builder.
     *
     * <p>Spring supplies the builder, allowing this service to create
     * an HTTP client using the application's configured client settings.</p>
     *
     * @param restClientBuilder Spring-managed builder used to create the HTTP client
     */
    public GreenhouseService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Fetches publicly available job listings from a Greenhouse job board.
     *
     * <p>The method sends a GET request to Greenhouse's Job Board API,
     * extracts the job records from the JSON response, and maps each
     * record into a LiveJob DTO.</p>
     *
     * <p>The request includes content=true to request job descriptions
     * as part of the returned job information.</p>
     *
     * <p>If the board token is missing, the response is invalid,
     * or an exception occurs during processing, the method returns
     * the jobs collected so far or an empty list.</p>
     *
     * @param boardToken Greenhouse board identifier used in the API URL
     * @param companyName company name associated with the job board
     * @return list of standardized LiveJob objects retrieved from Greenhouse
     */
    public List<LiveJob> fetchJobs(String boardToken, String companyName) {

        // Collection used to store successfully retrieved and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the board token before making an external API request.
         * A missing or blank token cannot identify a Greenhouse job board.
         */
        if (boardToken == null || boardToken.isBlank()) {
            return jobs;
        }

        try {

            /*
             * Send an HTTP GET request to Greenhouse's public Job Board API.
             *
             * {token} is a URI template variable replaced with boardToken.
             *
             * content=true requests job descriptions as part of the response.
             */
            JsonNode response = restClient.get()
                    .uri(
                        "https://boards-api.greenhouse.io/v1/boards/{token}/jobs?content=true",
                        boardToken
                    )
                    .retrieve() // Executes the HTTP request and retrieves the response.
                    .body(JsonNode.class); // Deserializes the JSON response into a Jackson JSON tree.

            /*
             * Validate the response before processing job records.
             *
             * Return an empty result if the response is null or does not
             * contain the expected jobs property.
             */
            if (response == null || !response.has("jobs")) {
                return jobs;
            }

            // Extract the JSON array containing the job listings.
            JsonNode jobList = response.get("jobs");

            /*
             * Iterate through the job records returned by Greenhouse.
             * Each record is extracted and mapped independently.
             */
            for (JsonNode job : jobList) {

                // Extract the unique job identifier assigned by Greenhouse.
                String externalId = job.path("id").asText("");

                // Extract the advertised job title.
                String title = job.path("title").asText("");

                /*
                 * Extract the nested location name.
                 *
                 * Greenhouse provides location information through
                 * a nested location object rather than a direct string.
                 */
                String location = job.path("location")
                        .path("name").asText("");

                // Extract the absolute URL of the original job listing.
                String jobUrl = job.path("absolute_url").asText("");

                /*
                 * Extract the job description supplied through the content field.
                 *
                 * The request includes content=true so that Greenhouse
                 * returns this field as part of the job response.
                 */
                String description = job.path("content").asText("");

                /*
                 * Map Greenhouse-specific response fields into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The source is set to "Greenhouse" to identify the
                 * external platform that supplied the listing.
                 *
                 * The company name comes from the method argument.
                 *
                 * Workplace type, salary, and posting date are currently
                 * set to null because this implementation does not extract
                 * those fields from the API response.
                 *
                 * The original job URL is also used as the application URL.
                 */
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

                // Add the standardized job listing to the result collection.
                jobs.add(liveJob);
            }

        } catch (Exception exception) {

            /*
             * Handle failures during the external API request or response
             * processing without propagating the exception to the caller.
             *
             * The failure is written to standard error for basic diagnostics.
             */
            System.err.println(
                    "Greenhouse request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        // Return all successfully mapped job listings.
        return jobs;
    }
}
