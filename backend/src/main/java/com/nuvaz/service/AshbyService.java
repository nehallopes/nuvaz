
package com.nuvaz.service;

// ArrayList is used to collect job listings retrieved from Ashby.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job listings
 * from the Ashby job platform.
 *
 * <p>Communicates with Ashby's public Job Posting API, extracts relevant
 * job information, and converts each listing into the standardized
 * {@link LiveJob} DTO used throughout Nuvaz.</p>
 *
 * <p>This service handles external API communication and response mapping.
 * It does not directly persist job records in the database.</p>
 *
 * <p>External API:
 * https://api.ashbyhq.com/posting-api/job-board/{boardName}</p>
 */
@Service // Registers this class as a Spring-managed service component.
public class AshbyService {

    /**
     * HTTP client used to communicate with the external Ashby API.
     *
     * <p>RestClient provides a fluent API for constructing and executing
     * HTTP requests.</p>
     */
    private final RestClient restClient;

    /**
     * Constructs the service with an injected RestClient builder.
     *
     * <p>Spring provides the builder, allowing the service to create
     * its HTTP client using the application's configured client settings.</p>
     *
     * @param restClientBuilder Spring-managed builder used to create the HTTP client
     */
    public AshbyService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Fetches publicly listed jobs from a specified Ashby job board.
     *
     * <p>The method sends a GET request to Ashby's public job-board API,
     * extracts the job records from the JSON response, filters out
     * unlisted positions, and maps the remaining records into LiveJob DTOs.</p>
     *
     * <p>If the board name is missing, the API response is invalid,
     * or an exception occurs during the request, the method returns
     * the jobs collected so far or an empty list.</p>
     *
     * @param boardName Ashby job-board identifier used in the API URL
     * @param companyName company name associated with the job board
     * @return list of standardized LiveJob objects retrieved from Ashby
     */
    public List<LiveJob> fetchJobs(String boardName, String companyName) {

        // Collection that will contain the successfully mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the board identifier before making an external request.
         * A missing or blank identifier cannot be used to retrieve a job board.
         */
        if (boardName == null || boardName.isBlank()) {
            return jobs;
        }

        try {

            /*
             * Send an HTTP GET request to Ashby's public job-board endpoint.
             *
             * includeCompensation=true requests compensation information
             * where the provider makes it available.
             *
             * {boardName} is a URI template variable populated using
             * the boardName method argument.
             */
            JsonNode response = restClient.get()
                    .uri(
                        "https://api.ashbyhq.com/posting-api/job-board/{boardName}?includeCompensation=true",
                        boardName
                    )
                    .retrieve() // Executes the request and retrieves the HTTP response.
                    .body(JsonNode.class); // Converts the JSON response into a Jackson JSON tree.

            /*
             * Validate the API response before attempting to process it.
             * Return an empty result if the response is missing or does
             * not contain the expected jobs property.
             */
            if (response == null || !response.has("jobs")) {
                return jobs;
            }

            // Extract the array containing the job records from the response.
            JsonNode jobList = response.get("jobs");

            /*
             * Process each job returned by Ashby.
             * Each JSON object is inspected and converted into a LiveJob DTO.
             */
            for (JsonNode job : jobList) {

                /*
                 * Only include publicly listed jobs.
                 *
                 * If isListed is missing or cannot be interpreted as true,
                 * the job is excluded from the results.
                 */
                if (!job.path("isListed").asBoolean(false)) {
                    continue;
                }

                // Extract the external job identifier assigned by Ashby.
                String externalId = job.path("id").asText("");

                // Extract the advertised job title.
                String title = job.path("title").asText("");

                // Extract the job location provided by Ashby.
                String location = job.path("locationName").asText("");

                // Extract the workplace arrangement, when available.
                String workplaceType =
                        job.path("workplaceType").asText("");

                // Extract the HTML-formatted job description.
                String description =
                        job.path("descriptionHtml").asText("");

                // Extract the URL of the original job listing.
                String jobUrl = job.path("jobUrl").asText("");

                // Extract the URL used to apply for the position.
                String applyUrl = job.path("applyUrl").asText("");

                // Extract the publication date or timestamp.
                String postedAt =
                        job.path("publishedAt").asText("");

                /*
                 * Map the provider-specific JSON fields into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The source is set to "Ashby" so Nuvaz can identify
                 * which external platform supplied the listing.
                 *
                 * Salary is currently set to null because this implementation
                 * does not extract compensation data from the response.
                 *
                 * If Ashby does not provide a separate application URL,
                 * the original job URL is used as a fallback.
                 */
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

                // Add the standardized job listing to the result collection.
                jobs.add(liveJob);
            }

        } catch (Exception exception) {

            /*
             * Handle failures during the external API request or response
             * processing without allowing this provider failure to propagate
             * out of the method.
             *
             * The error is written to standard error for basic diagnostics.
             */
            System.err.println(
                    "Ashby request failed for "
                    + companyName + ": " + exception.getMessage()
            );
        }

        // Return all successfully mapped jobs collected during processing.
        return jobs;
    }
}
