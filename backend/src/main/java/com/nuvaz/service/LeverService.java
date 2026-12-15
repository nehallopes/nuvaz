
package com.nuvaz.service;

// Java collection classes used to store the retrieved job listings.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job listings
 * from Lever-hosted company career pages.
 *
 * <p>Communicates with Lever's public Postings API, extracts job
 * information from the returned JSON response, and maps each posting
 * into Nuvaz's standardized LiveJob DTO.</p>
 *
 * <p>The site name identifies the Lever posting site, while the company
 * name is supplied by the caller and associated with each job listing.</p>
 *
 * <p>This service handles external API communication and data mapping.
 * It does not directly persist retrieved job listings in the database.</p>
 *
 * <p>External API:
 * https://api.lever.co/v0/postings/{siteName}?mode=json</p>
 */
@Service // Registers LeverService as a Spring-managed service component.
public class LeverService {

    /**
     * HTTP client used to send requests to Lever's public API.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using an injected RestClient builder.
     *
     * <p>Spring provides the builder, allowing the service to create
     * an HTTP client using the application's configured client settings.</p>
     *
     * @param restClientBuilder Spring-managed builder used to create the HTTP client
     */
    public LeverService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Fetches publicly available job postings from a Lever posting site.
     *
     * <p>Sends a GET request to Lever's Postings API, processes the
     * returned JSON array, and converts each posting into a LiveJob DTO.</p>
     *
     * <p>If the site name is missing or the API response is null or
     * not an array, the method returns an empty list.</p>
     *
     * @param siteName Lever posting site identifier used in the API URL
     * @param companyName company name associated with the retrieved listings
     * @return list of standardized LiveJob objects retrieved from Lever
     */
    public List<LiveJob> fetchJobs(String siteName, String companyName) {

        // Collection used to store successfully retrieved and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the site name before making an external API request.
         * A missing or blank value cannot identify the Lever posting site.
         */
        if (siteName == null || siteName.isBlank()) {
            return jobs;
        }

        try {

            /*
             * Send an HTTP GET request to Lever's public Postings API.
             *
             * {siteName} is a URI template variable replaced with the
             * supplied site identifier.
             *
             * mode=json requests the postings in JSON format.
             */
            JsonNode response = restClient.get()
                    .uri(
                        "https://api.lever.co/v0/postings/{siteName}?mode=json",
                        siteName
                    )
                    .retrieve() // Executes the HTTP request and retrieves the response.
                    .body(JsonNode.class); // Deserializes the response into a Jackson JSON tree.

            /*
             * Validate the response structure before processing records.
             *
             * Lever is expected to return an array of job postings.
             * Return an empty collection if the response is missing
             * or does not have the expected array structure.
             */
            if (response == null || !response.isArray()) {
                return jobs;
            }

            /*
             * Iterate through the job postings returned by Lever.
             * Each JSON object is mapped into Nuvaz's common job format.
             */
            for (JsonNode job : response) {

                // Extract the unique job identifier assigned by Lever.
                String externalId = job.path("id").asText("");

                // Extract the advertised job title.
                String title = job.path("text").asText("");

                /*
                 * Extract the nested categories object.
                 *
                 * Lever groups certain job classification fields,
                 * including location, inside this object.
                 */
                JsonNode categories = job.path("categories");

                // Extract the location from the categories object.
                String location =
                        categories.path("location").asText("");

                // Extract the workplace arrangement when provided.
                String workplaceType =
                        job.path("workplaceType").asText("");

                // Extract the job description.
                String description =
                        job.path("description").asText("");

                // Extract the URL of the publicly hosted job posting.
                String jobUrl =
                        job.path("hostedUrl").asText("");

                // Extract the direct application URL when available.
                String applyUrl =
                        job.path("applyUrl").asText("");

                // Extract the posting creation timestamp.
                String postedAt =
                        job.path("createdAt").asText("");

                // Extract the salary description when supplied by Lever.
                String salary =
                        job.path("salaryDescription").asText("");

                /*
                 * Convert the provider-specific fields into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The source is set to "Lever" so downstream application
                 * logic can identify where the listing originated.
                 *
                 * The company name comes from the method argument.
                 *
                 * If Lever does not provide a separate application URL,
                 * the hosted job URL is used as a fallback.
                 */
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

                // Add the standardized listing to the result collection.
                jobs.add(liveJob);
            }

        } catch (Exception exception) {

            /*
             * Handle failures during the external API request or
             * response processing without propagating the exception
             * to the caller.
             *
             * The error is written to standard error for basic diagnostics.
             */
            System.err.println(
                    "Lever request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        // Return all successfully mapped job listings.
        return jobs;
    }
}
