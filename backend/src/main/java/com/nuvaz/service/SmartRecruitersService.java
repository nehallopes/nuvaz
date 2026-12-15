
package com.nuvaz.service;

// Collections used to store job listings and assemble location and description values.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job postings
 * from SmartRecruiters company career sites.
 *
 * <p>Communicates with SmartRecruiters' public Job Posting API to retrieve
 * paginated posting summaries and additional details for individual jobs.</p>
 *
 * <p>The service extracts company information, job titles, locations,
 * descriptions, publication dates, and application URLs, then converts
 * the results into Nuvaz's standardized LiveJob DTO.</p>
 *
 * <p>Job discovery is intentionally separated from application submission.
 * This service only retrieves publicly available job information.
 * Actual application submission is handled by a separate authenticated
 * integration.</p>
 *
 * <p>This service handles external API communication and data mapping.
 * It does not directly persist retrieved job listings in the database.</p>
 */
@Service
public class SmartRecruitersService {

    /**
     * Maximum number of job postings requested in a single API page.
     */
    private static final int PAGE_SIZE = 100;

    /**
     * Maximum number of API pages retrieved during one fetch operation.
     *
     * <p>This limit bounds the number of pagination requests made
     * for a configured company.</p>
     */
    private static final int MAX_PAGES = 2;

    /**
     * HTTP client used to communicate with SmartRecruiters' API.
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
    public SmartRecruitersService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.build();
    }

    /**
     * Fetches published job postings for a SmartRecruiters company.
     *
     * <p>The company identifier is used to construct the public API URL.
     * The method retrieves posting summaries in pages and requests
     * additional details for each valid posting.</p>
     *
     * <p>Pagination is controlled by PAGE_SIZE and MAX_PAGES.
     * Processing stops when the API response is invalid, the result
     * collection is empty, all reported postings have been retrieved,
     * or the configured page limit is reached.</p>
     *
     * @param companyIdentifier SmartRecruiters company identifier,
     *                          corresponding to the final path segment
     *                          of its public career-site URL
     * @param configuredCompanyName company display name supplied by application configuration
     * @return list of standardized LiveJob objects retrieved from SmartRecruiters
     */
    public List<LiveJob> fetchJobs(String companyIdentifier, String configuredCompanyName) {

        // Collection used to store successfully retrieved and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the company identifier before making an external API request.
         * A missing or blank identifier cannot identify the target company.
         */
        if (companyIdentifier == null || companyIdentifier.isBlank()) {
            return jobs;
        }

        try {

            /*
             * Initialize pagination state.
             *
             * offset identifies the starting position of the next result page.
             * totalFound tracks the total number of postings reported by the API.
             * pageCount tracks how many pages have been processed.
             *
             * Integer.MAX_VALUE allows the first request to execute before
             * the actual total number of postings is known.
             */
            int offset = 0;
            int totalFound = Integer.MAX_VALUE;
            int pageCount = 0;

            /*
             * Retrieve posting summaries while additional results remain
             * and the configured maximum page count has not been reached.
             */
            while (offset < totalFound && pageCount < MAX_PAGES) {

                /*
                 * Request one page of published job postings.
                 *
                 * limit controls the maximum number of records returned.
                 * offset determines where the next page begins.
                 */
                JsonNode response = restClient.get()
                        .uri("https://api.smartrecruiters.com/v1/companies/{company}/postings?limit={limit}&offset={offset}",
                                companyIdentifier, PAGE_SIZE, offset)
                        .retrieve()
                        .body(JsonNode.class);

                /*
                 * Validate the response and its content array.
                 * Stop pagination if the response is unavailable or
                 * does not contain the expected array structure.
                 */
                if (response == null || !response.path("content").isArray()) {
                    break;
                }

                // Extract the posting summaries returned for the current page.
                JsonNode content = response.path("content");

                /*
                 * Read the total number of available postings.
                 * If totalFound is missing, use the current offset plus
                 * the number of records returned on this page.
                 */
                totalFound = response.path("totalFound").asInt(offset + content.size());

                // Stop when the API returns an empty page.
                if (content.size() == 0) {
                    break;
                }

                /*
                 * Process each posting summary.
                 * The detail method retrieves additional information
                 * required to construct a complete LiveJob DTO.
                 */
                for (JsonNode posting : content) {

                    LiveJob liveJob = fetchPostingDetails(
                            companyIdentifier,
                            configuredCompanyName,
                            posting
                    );

                    // Add successfully retrieved detail records to the result collection.
                    if (liveJob != null) {
                        jobs.add(liveJob);
                    }
                }

                /*
                 * Advance the offset by the number of records returned.
                 * Increment the page counter after processing the current page.
                 */
                offset += content.size();
                pageCount++;
            }

        } catch (Exception exception) {

            /*
             * Handle failures during summary retrieval or pagination.
             * Any listings collected before the failure remain available
             * to be returned to the caller.
             */
            System.err.println("SmartRecruiters request failed for "
                    + configuredCompanyName + " (" + companyIdentifier + "): "
                    + exception.getMessage());
        }

        // Return all successfully retrieved and mapped job listings.
        return jobs;
    }

    /**
     * Retrieves the detailed information for an individual job posting.
     *
     * <p>Uses the posting identifier to request the full posting record
     * from SmartRecruiters. The detail response is preferred when available,
     * while the summary response provides fallback values for selected fields.</p>
     *
     * <p>If the posting identifier is missing or the detail request fails,
     * the method returns null. The calling method excludes null results
     * from the final collection.</p>
     *
     * @param companyIdentifier SmartRecruiters company identifier
     * @param configuredCompanyName configured company display name
     * @param posting JSON object containing the job summary
     * @return standardized LiveJob DTO, or null when details cannot be retrieved
     */
    private LiveJob fetchPostingDetails(
            String companyIdentifier,
            String configuredCompanyName,
            JsonNode posting) {

        // Extract the posting identifier required by the detail endpoint.
        String postingId = posting.path("id").asText("");

        /*
         * Reject summaries without a posting identifier.
         * A valid identifier is required to retrieve the individual posting.
         */
        if (postingId.isBlank()) {
            return null;
        }

        try {

            /*
             * Request the full details for the selected posting.
             *
             * Both the company identifier and posting identifier
             * are supplied as URI template parameters.
             */
            JsonNode details = restClient.get()
                    .uri("https://api.smartrecruiters.com/v1/companies/{company}/postings/{postingId}",
                            companyIdentifier, postingId)
                    .retrieve()
                    .body(JsonNode.class);

            // Stop processing when the API does not return a detail response.
            if (details == null) {
                return null;
            }

            /*
             * Determine the job title.
             * Prefer the detailed response and fall back to the summary title.
             */
            String title = firstNonBlank(
                    details.path("name").asText(""),
                    posting.path("name").asText("")
            );

            /*
             * Determine the company display name.
             * Prefer the company name from the detailed response,
             * then the summary response, and finally the configured name.
             */
            String companyName = firstNonBlank(
                    details.path("company").path("name").asText(""),
                    posting.path("company").path("name").asText(""),
                    configuredCompanyName
            );

            /*
             * Select the location object.
             *
             * Use the detailed location when the details response contains
             * the location property. Otherwise, fall back to the summary.
             */
            JsonNode locationNode = details.has("location")
                    ? details.path("location")
                    : posting.path("location");

            // Convert structured location information into readable text.
            String location = formatLocation(locationNode);

            /*
             * Identify remote work using the remote flag in the selected
             * location object. Other workplace arrangements are not inferred.
             */
            String workplaceType = locationNode.path("remote").asBoolean(false)
                    ? "Remote" : "";

            /*
             * Extract and combine the available job-ad sections.
             * The helper preserves the supported sections in a consistent order.
             */
            String description = extractDescription(details.path("jobAd").path("sections"));

            // Extract the direct application URL supplied by SmartRecruiters.
            String applyUrl = details.path("applyUrl").asText("");

            /*
             * Determine the job URL.
             * If a direct application URL is unavailable, construct the
             * public SmartRecruiters job-page URL from the company and posting IDs.
             */
            String jobUrl = applyUrl.isBlank()
                    ? "https://jobs.smartrecruiters.com/" + companyIdentifier + "/" + postingId
                    : applyUrl;

            /*
             * Extract the posting release date.
             * Prefer the detailed response and fall back to the summary date.
             */
            String postedAt = firstNonBlank(
                    details.path("releasedDate").asText(""),
                    posting.path("releasedDate").asText("")
            );

            /*
             * Map the retrieved information into Nuvaz's standardized DTO.
             *
             * The external identifier combines the company identifier
             * and posting identifier to create a provider-scoped job ID.
             *
             * Salary is currently set to null because this implementation
             * does not extract a salary field.
             */
            return new LiveJob(
                    companyIdentifier + ":" + postingId,
                    "SmartRecruiters",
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

        } catch (Exception exception) {

            /*
             * Handle failures for the individual posting detail request.
             * Unlike the Rippling implementation, this service returns null
             * when details cannot be retrieved, so the calling method
             * excludes that posting from the final results.
             */
            System.err.println("SmartRecruiters posting details failed for "
                    + configuredCompanyName + " job " + postingId + ": "
                    + exception.getMessage());

            return null;
        }
    }

    /**
     * Builds a readable location string from structured location fields.
     *
     * <p>Extracts city, region, and country values when available
     * and combines them using comma separators.</p>
     *
     * <p>If the location is marked as remote, the remote designation
     * is included in the resulting value.</p>
     *
     * @param location JSON object containing location information
     * @return formatted location string, including remote designation when applicable
     */
    private String formatLocation(JsonNode location) {

        // Temporary collection used to assemble available location components.
        List<String> parts = new ArrayList<>();

        // Extract available geographic components in display order.
        addIfPresent(parts, location.path("city").asText(""));
        addIfPresent(parts, location.path("region").asText(""));
        addIfPresent(parts, location.path("country").asText(""));

        // Combine available geographic values into a single location string.
        String formatted = String.join(", ", parts);

        /*
         * Append a remote designation when the provider marks
         * the position as remote.
         *
         * If no geographic information is available, return Remote
         * as the complete location value.
         */
        if (location.path("remote").asBoolean(false)) {
            return formatted.isBlank() ? "Remote" : formatted + " (Remote)";
        }

        return formatted;
    }

    /**
     * Extracts and combines supported job-ad sections.
     *
     * <p>Reads the title and text of the following sections when present:
     * company description, job description, qualifications,
     * and additional information.</p>
     *
     * <p>The sections are processed in a defined order and combined
     * into a single description string separated by blank lines.</p>
     *
     * @param sections JSON object containing the job-ad sections
     * @return combined job description, or an empty string when unavailable
     */
    private String extractDescription(JsonNode sections) {

        /*
         * Validate the section structure before attempting to extract
         * individual description components.
         */
        if (sections == null || !sections.isObject()) {
            return "";
        }

        // Collection used to assemble the final job description.
        List<String> paragraphs = new ArrayList<>();

        /*
         * Define the supported section names in the order
         * in which they should appear in the final description.
         */
        String[] sectionNames = {
                "companyDescription",
                "jobDescription",
                "qualifications",
                "additionalInformation"
        };

        // Process each supported section independently.
        for (String sectionName : sectionNames) {

            // Retrieve the current section object.
            JsonNode section = sections.path(sectionName);

            // Extract the section heading and body text.
            String heading = section.path("title").asText("");
            String text = section.path("text").asText("");

            // Preserve a nonblank section heading.
            if (!heading.isBlank()) {
                paragraphs.add(heading);
            }

            // Preserve the section's descriptive content when available.
            if (!text.isBlank()) {
                paragraphs.add(text);
            }
        }

        // Combine all available sections into one readable description.
        return String.join("\n\n", paragraphs);
    }

    /**
     * Adds a nonblank text value to a collection after trimming whitespace.
     *
     * <p>This helper is used when constructing structured location values.
     * Missing or whitespace-only values are excluded.</p>
     *
     * @param values destination collection for location components
     * @param value candidate text value
     */
    private void addIfPresent(List<String> values, String value) {

        if (value != null && !value.isBlank()) {
            values.add(value.trim());
        }
    }

    /**
     * Returns the first nonblank value from the supplied candidates.
     *
     * <p>Values are evaluated in order. The first usable value is returned.
     * If no usable value exists, an empty string is returned.</p>
     *
     * @param values candidate text values
     * @return first nonblank value, or an empty string
     */
    private String firstNonBlank(String... values) {

        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }

        return "";
    }
}
