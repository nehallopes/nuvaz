
package com.nuvaz.service;

// Collection classes used to store job listings and construct location strings.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job listings
 * from Breezy HR career boards.
 *
 * <p>Communicates with Breezy HR's public JSON career-board feed,
 * extracts available job information, and maps each valid listing
 * into Nuvaz's standardized {@link LiveJob} DTO.</p>
 *
 * <p>The Breezy HR feed does not provide full job descriptions through
 * this integration. Consequently, the description field is currently
 * populated with an empty string.</p>
 *
 * <p>This service handles external API communication, response parsing,
 * data extraction, and normalization. It does not directly persist
 * job listings in the database.</p>
 *
 * <p>External API format:
 * https://{companySlug}.breezy.hr/json</p>
 */
@Service // Registers BreezyService as a Spring-managed service component.
public class BreezyService {

    /**
     * HTTP client used to communicate with Breezy HR's public JSON feed.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using an injected RestClient builder.
     *
     * <p>Spring supplies the builder, allowing the HTTP client to use
     * the application's configured client settings.</p>
     *
     * @param builder Spring-managed builder used to create the HTTP client
     */
    public BreezyService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Fetches publicly available job listings from a Breezy HR company board.
     *
     * <p>The company slug identifies the career board used to construct
     * the external API URL. The configured company name provides a
     * fallback when the API response does not contain a company name.</p>
     *
     * <p>The method validates the response, iterates through the returned
     * job records, extracts available information, and converts valid
     * records into LiveJob DTOs.</p>
     *
     * @param companySlug Breezy HR career-board identifier used in the API URL
     * @param configuredCompany configured company name used as a fallback
     * @return list of standardized job listings retrieved from Breezy HR
     */
    public List<LiveJob> fetchJobs(String companySlug, String configuredCompany) {

        // Collection used to store successfully extracted and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the company slug before making an external API request.
         * A missing or blank slug cannot identify a Breezy HR career board.
         */
        if (companySlug == null || companySlug.isBlank()) return jobs;

        try {

            /*
             * Send an HTTP GET request to the company's public Breezy HR feed.
             *
             * The {slug} URI template variable is replaced with companySlug.
             * The response is deserialized into a Jackson JsonNode tree.
             */
            JsonNode response = restClient.get()
                    .uri("https://{slug}.breezy.hr/json", companySlug)
                    .retrieve()
                    .body(JsonNode.class);

            /*
             * Validate the response structure.
             *
             * This integration expects the API to return a JSON array
             * containing job records directly, rather than an object
             * containing a nested jobs property.
             */
            if (response == null || !response.isArray()) return jobs;

            /*
             * Process each job record returned by Breezy HR.
             * Each item is mapped independently into a LiveJob DTO.
             */
            for (JsonNode item : response) {

                /*
                 * Extract the external job identifier.
                 *
                 * Breezy HR may expose the identifier through either
                 * the "id" or "friendly_id" property. The first helper
                 * selects the first available nonblank value.
                 */
                String id = first(item.path("id").asText(""),
                        item.path("friendly_id").asText(""));

                // Extract the advertised job title.
                String title = item.path("name").asText("");

                /*
                 * Skip records that do not have a usable external identifier
                 * or job title. These fields are important for identifying
                 * and displaying a meaningful job listing.
                 */
                if (id.isBlank() || title.isBlank()) continue;

                /*
                 * Extract the nested location object.
                 * Breezy HR provides location details through separate fields.
                 */
                JsonNode locationNode = item.path("location");

                /*
                 * Combine available location components into one readable string.
                 *
                 * Empty or missing components are excluded by the join helper.
                 * Example: "Chicago, Illinois, United States".
                 */
                String location = join(locationNode.path("city").asText(""),
                        locationNode.path("state").asText(""),
                        locationNode.path("country").path("name").asText(""));

                // Determines whether Breezy HR explicitly identifies the job as remote.
                boolean remote = locationNode.path("is_remote").asBoolean(false);

                // Extract the original job listing URL.
                String jobUrl = item.path("url").asText("");

                // Extract the publication date or timestamp.
                String postedAt = item.path("published_date").asText("");

                // Extract the employment type or category from the nested type object.
                String employment = item.path("type").path("name").asText("");

                // Extract salary information when supplied by the feed.
                String salary = item.path("salary").asText("");

                /*
                 * Determine the company name.
                 *
                 * Prefer the company name included in the API response.
                 * If unavailable, use the configured company name supplied
                 * by the caller.
                 */
                String company = first(item.path("company").path("name").asText(""),
                        configuredCompany);

                /*
                 * Convert the Breezy HR record into Nuvaz's standardized LiveJob DTO.
                 *
                 * Provider-specific field names are mapped to the common
                 * LiveJob structure used by the rest of the application.
                 *
                 * Workplace type:
                 * - "Remote" when the API explicitly marks the job as remote.
                 * - Otherwise, use the employment type provided by Breezy HR.
                 *
                 * Description:
                 * - Empty string because the public feed does not provide
                 *   full job descriptions through this integration.
                 *
                 * Application URL:
                 * - Uses the original job URL as the application URL.
                 */
                jobs.add(new LiveJob(id, "Breezy HR", title, company, location,
                        remote ? "Remote" : employment, salary, "",
                        jobUrl, jobUrl, postedAt));
            }

        } catch (Exception ex) {

            /*
             * Handle failures during the HTTP request or response processing.
             *
             * The exception is logged to standard error, and the method
             * continues to its return statement with any jobs collected
             * before the failure.
             */
            System.err.println("Breezy HR fetch failed for " + companySlug + ": "
                    + ex.getMessage());
        }

        // Return all successfully mapped job listings.
        return jobs;
    }

    /**
     * Returns the first non-null, nonblank value from the supplied strings.
     *
     * <p>Each candidate value is trimmed before being returned.
     * If none of the values contains usable text, an empty string is returned.</p>
     *
     * <p>This helper is used to provide fallback values for fields such as
     * external job identifiers and company names.</p>
     *
     * @param values candidate strings to evaluate in priority order
     * @return first nonblank trimmed value, or an empty string if none exists
     */
    private static String first(String... values) {

        // Examine candidate values in the order supplied by the caller.
        for (String value : values)

            // Return the first value that is neither null nor blank.
            if (value != null && !value.isBlank()) return value.trim();

        // No usable value was found.
        return "";
    }

    /**
     * Combines multiple location components into a comma-separated string.
     *
     * <p>Null, blank, or whitespace-only values are excluded.
     * Remaining values are trimmed before being joined.</p>
     *
     * <p>Example:
     * join("Chicago", "Illinois", "United States")
     * returns "Chicago, Illinois, United States".</p>
     *
     * @param values location components to combine
     * @return comma-separated location string, or an empty string if no components exist
     */
    private static String join(String... values) {

        // Temporary collection containing only valid location components.
        List<String> parts = new ArrayList<>();

        // Examine each supplied location component.
        for (String value : values)

            // Ignore missing or blank values and retain trimmed components.
            if (value != null && !value.isBlank()) parts.add(value.trim());

        // Combine the available components into one readable location string.
        return String.join(", ", parts);
    }
}
