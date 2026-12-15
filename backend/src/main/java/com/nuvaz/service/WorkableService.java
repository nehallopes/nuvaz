
package com.nuvaz.service;

// Collections used to store job listings and assemble location information.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job postings
 * from Workable career-site widgets.
 *
 * <p>The service communicates with Workable's public career-site widget
 * endpoint using the configured account slug. It extracts job information
 * from the JSON response and converts each valid posting into Nuvaz's
 * standardized LiveJob DTO.</p>
 *
 * <p>The account slug corresponds to the account identifier used in
 * a public Workable career-site URL, such as apply.workable.com/{slug}.</p>
 *
 * <p>This service is responsible for external job retrieval and data
 * transformation. It does not directly persist job listings or submit
 * job applications.</p>
 */
@Service
public class WorkableService {

    /**
     * HTTP client used to communicate with Workable's public API.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using Spring's configured RestClient builder.
     *
     * @param builder Spring-managed builder used to create the HTTP client
     */
    public WorkableService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Retrieves published job postings for a configured Workable account.
     *
     * <p>The method requests the account's public career-site widget data,
     * validates the response structure, and processes each available job.</p>
     *
     * <p>Each posting is checked for a usable identifier and title before
     * being mapped into a LiveJob DTO. Records that do not contain these
     * required values are skipped.</p>
     *
     * @param accountSlug Workable account identifier used in the public careers URL
     * @param configuredCompany configured company display name used as a fallback
     * @return list of standardized LiveJob objects retrieved from Workable
     */
    public List<LiveJob> fetchJobs(String accountSlug, String configuredCompany) {

        // Collection used to store successfully retrieved job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the account slug before making an external request.
         * A missing or blank identifier cannot identify the target account.
         */
        if (blank(accountSlug)) return jobs;

        try {

            /*
             * Request the public Workable career-site widget response.
             *
             * The details parameter requests the detailed job information
             * exposed by this widget endpoint.
             */
            JsonNode response = restClient.get()
                    .uri("https://apply.workable.com/api/v1/widget/accounts/{slug}?details=true",
                            accountSlug)
                    .retrieve()
                    .body(JsonNode.class);

            /*
             * Extract the jobs array from the response.
             * The null check protects against an unavailable response,
             * while the array check validates the expected JSON structure.
             */
            JsonNode items = response == null ? null : response.path("jobs");

            // Return an empty result when the response does not contain a jobs array.
            if (items == null || !items.isArray()) return jobs;

            /*
             * Determine the company display name.
             * Prefer the company name returned by Workable and fall back
             * to the name supplied through application configuration.
             */
            String company = first(response.path("name").asText(""), configuredCompany);

            // Process each job posting returned by the widget endpoint.
            for (JsonNode item : items) {

                /*
                 * Determine the external job identifier.
                 * Prefer the Workable shortcode and fall back to the job ID.
                 */
                String id = first(item.path("shortcode").asText(""), item.path("id").asText(""));

                // Extract the job title.
                String title = item.path("title").asText("");

                /*
                 * Skip incomplete records.
                 * A usable identifier and title are required to create
                 * a meaningful job listing.
                 */
                if (blank(id) || blank(title)) continue;

                // Extract the public job-page URL.
                String jobUrl = item.path("url").asText("");

                /*
                 * Extract the direct application URL.
                 * If it is not provided, use the public job-page URL
                 * as the fallback destination.
                 */
                String applyUrl = first(item.path("application_url").asText(""), jobUrl);

                /*
                 * Determine the job location.
                 * Prefer the provider's combined location value.
                 * If unavailable, construct a location from city, state,
                 * and country fields.
                 */
                String location = first(item.path("location").asText(""),
                        join(item.path("city").asText(""), item.path("state").asText(""),
                                item.path("country").asText("")));

                /*
                 * Read the telecommuting flag to identify remote positions.
                 * When the flag is false or unavailable, no remote designation
                 * is assigned at this stage.
                 */
                String workplace = item.path("telecommuting").asBoolean(false) ? "Remote" : "";

                // Extract the employment arrangement supplied by Workable.
                String employment = item.path("employment_type").asText("");

                // Extract the job description.
                String description = item.path("description").asText("");

                // Extract the publication date supplied by Workable.
                String postedAt = item.path("published_on").asText("");

                /*
                 * Convert the provider-specific JSON record into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The workplaceType field prefers the remote designation
                 * and falls back to the employment type.
                 *
                 * Salary is currently not extracted and is therefore null.
                 */
                jobs.add(new LiveJob(
                        id,
                        "Workable",
                        title,
                        company,
                        location,
                        first(workplace, employment),
                        null,
                        description,
                        jobUrl,
                        applyUrl,
                        postedAt
                ));
            }

        } catch (Exception ex) {

            /*
             * Handle failures during the external API request or response
             * processing. Any records collected before the failure remain
             * available in the result collection.
             */
            System.err.println("Workable fetch failed for " + accountSlug + ": " + ex.getMessage());
        }

        // Return all successfully mapped job listings.
        return jobs;
    }

    /**
     * Checks whether a text value is null or contains only whitespace.
     *
     * <p>Centralizes blank-value validation so that input checks and
     * fallback logic use consistent behaviour.</p>
     *
     * @param value text value to validate
     * @return true when the value is null or blank; otherwise false
     */
    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Returns the first nonblank value from the supplied candidates.
     *
     * <p>Values are evaluated in their original order. Null and blank
     * values are ignored, and the selected value is trimmed before
     * being returned.</p>
     *
     * @param values candidate text values
     * @return first nonblank trimmed value, or an empty string
     */
    private static String first(String... values) {
        for (String value : values) if (!blank(value)) return value.trim();
        return "";
    }

    /**
     * Combines multiple nonblank text values into a comma-separated string.
     *
     * <p>Null and whitespace-only values are excluded. Each included
     * value is trimmed before the values are joined.</p>
     *
     * <p>This helper is used to construct readable locations from
     * separate geographic fields.</p>
     *
     * @param values text values to combine
     * @return comma-separated string containing the available values
     */
    private static String join(String... values) {
        List<String> parts = new ArrayList<>();
        for (String value : values) if (!blank(value)) parts.add(value.trim());
        return String.join(", ", parts);
    }
}
