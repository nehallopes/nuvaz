
package com.nuvaz.service;

// Collections used to store job listings, locations, and description sections.
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving publicly available job listings
 * from Rippling career boards.
 *
 * <p>Communicates with Rippling's public career-board API to retrieve
 * paginated job summaries and, when available, additional information
 * through individual job-detail requests.</p>
 *
 * <p>The service maps the retrieved information into Nuvaz's standardized
 * LiveJob DTO so that listings from Rippling can be processed consistently
 * alongside listings from other recruitment platforms.</p>
 *
 * <p>Job retrieval is limited to a maximum number of pages to prevent
 * an unbounded pagination loop. If an individual detail request fails,
 * the corresponding summary listing is retained rather than discarded.</p>
 *
 * <p>This service handles external API communication and data mapping.
 * It does not directly persist retrieved job listings in the database.</p>
 *
 * <p>Public board URL pattern:
 * https://ats.rippling.com/{slug}/jobs</p>
 */
@Service
public class RipplingService {

    /**
     * Maximum number of result pages requested from the Rippling API.
     *
     * <p>This limit provides a bound on the number of paginated requests
     * performed during a single fetch operation.</p>
     */
    private static final int MAX_PAGES = 5;

    /**
     * HTTP client used to communicate with Rippling's API.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using an injected RestClient builder.
     *
     * <p>Spring supplies the builder, allowing the service to create
     * an HTTP client using the application's configured client settings.</p>
     *
     * @param builder Spring-managed builder used to create the HTTP client
     */
    public RipplingService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Retrieves job listings from a Rippling career board.
     *
     * <p>The method requests job summaries page by page, validates the
     * returned records, and retrieves additional details for each valid
     * listing through the detail endpoint.</p>
     *
     * <p>Pagination stops when the response is unavailable, the current
     * page contains no job items, the reported final page is reached,
     * or the configured maximum page count is reached.</p>
     *
     * @param boardSlug public Rippling career-board identifier
     * @param configuredCompany company display name supplied by application configuration
     * @return list of standardized LiveJob objects retrieved from Rippling
     */
    public List<LiveJob> fetchJobs(String boardSlug, String configuredCompany) {

        // Collection used to store successfully retrieved and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the board identifier before making an external request.
         * A missing or blank slug cannot identify a Rippling career board.
         */
        if (boardSlug == null || boardSlug.isBlank()) return jobs;

        try {

            /*
             * Request job summaries one page at a time.
             *
             * The page variable is supplied as a URI template parameter.
             * The loop is bounded by MAX_PAGES to limit the number of
             * requests made during one retrieval operation.
             */
            for (int page = 0; page < MAX_PAGES; page++) {

                // Retrieve the current page of job summaries from Rippling.
                JsonNode response = restClient.get()
                        .uri("https://ats.rippling.com/api/v2/board/{slug}/jobs?page={page}",
                                boardSlug, page)
                        .retrieve()
                        .body(JsonNode.class);

                /*
                 * Stop pagination if the API does not return a response.
                 * There are no further records that can be processed.
                 */
                if (response == null) break;

                /*
                 * Extract and validate the items array.
                 * An empty or invalid array indicates that there are
                 * no usable job summaries on the current page.
                 */
                JsonNode items = response.path("items");
                if (!items.isArray() || items.isEmpty()) break;

                /*
                 * Process each summary returned on the current page.
                 * Required identifying fields are checked before requesting
                 * the corresponding job-detail endpoint.
                 */
                for (JsonNode item : items) {

                    // Extract the job identifier assigned by Rippling.
                    String id = item.path("id").asText("");

                    // Extract the job title from the summary record.
                    String title = item.path("name").asText("");

                    /*
                     * Skip summaries without an identifier or title.
                     * These fields are required to identify and represent
                     * the job listing reliably.
                     */
                    if (id.isBlank() || title.isBlank()) continue;

                    /*
                     * Retrieve the additional job information and add
                     * the resulting LiveJob DTO to the collection.
                     *
                     * fetchDetails preserves the summary information
                     * if the optional detail request is unavailable.
                     */
                    jobs.add(fetchDetails(boardSlug, id, title, item, configuredCompany));
                }

                /*
                 * Read the total number of pages reported by the API.
                 * If the field is unavailable, default to the current
                 * page number plus one.
                 */
                int totalPages = response.path("totalPages").asInt(page + 1);

                /*
                 * Stop when the current page is the final reported page.
                 * The loop's MAX_PAGES condition also provides an upper bound.
                 */
                if (page + 1 >= totalPages) break;
            }

        } catch (Exception ex) {

            /*
             * Handle failures during pagination or summary retrieval.
             * Any listings collected before the failure remain available
             * to be returned to the calling service.
             */
            System.err.println("Rippling fetch failed for " + boardSlug + ": "
                    + ex.getMessage());
        }

        // Return all successfully collected Rippling job listings.
        return jobs;
    }

    /**
     * Retrieves additional information for an individual Rippling job.
     *
     * <p>Starts with the summary information already available and attempts
     * to retrieve a more detailed representation through the job-detail API.</p>
     *
     * <p>When the detail request succeeds, additional fields such as
     * description, employment type, publication date, work locations,
     * and salary are extracted.</p>
     *
     * <p>If the detail request fails or returns no usable response,
     * a LiveJob DTO is created from the summary information instead.
     * This prevents an unavailable detail endpoint from discarding
     * an otherwise valid job listing.</p>
     *
     * @param slug Rippling career-board identifier
     * @param id unique identifier of the requested job
     * @param title job title extracted from the summary
     * @param summary JSON object containing the job summary
     * @param company configured company display name
     * @return standardized LiveJob DTO containing detailed or summary information
     */
    private LiveJob fetchDetails(String slug, String id, String title,
            JsonNode summary, String company) {

        /*
         * Extract initial values from the summary response.
         * These values provide a fallback if the detail request fails.
         */
        String jobUrl = summary.path("url").asText("");
        String location = readLocations(summary.path("locations"));
        String department = summary.path("department").path("name").asText("");

        try {

            /*
             * Request the detailed representation of the selected job.
             *
             * Both the board slug and job ID are supplied as URI
             * template parameters.
             */
            JsonNode details = restClient.get()
                    .uri("https://ats.rippling.com/api/v2/board/{slug}/jobs/{id}", slug, id)
                    .retrieve()
                    .body(JsonNode.class);

            /*
             * Process detailed information when the API returns
             * a non-null response.
             */
            if (details != null) {

                // Prefer the detailed job title, falling back to the summary title.
                title = first(details.path("name").asText(""), title);

                // Prefer the detailed job URL, falling back to the summary URL.
                jobUrl = first(details.path("url").asText(""), jobUrl);

                /*
                 * Combine the company and role description sections.
                 * Nonblank sections are separated by blank lines.
                 */
                String description = join(
                        details.path("description").path("company").asText(""),
                        details.path("description").path("role").asText(""));

                // Extract the job creation or publication timestamp.
                String postedAt = details.path("createdOn").asText("");

                // Extract the employment classification from the detailed record.
                String employment = details.path("employmentType").asText("");

                /*
                 * Extract detailed work locations.
                 * If no detailed locations are available, the summary
                 * locations will be used in the final DTO.
                 */
                String detailedLocation = readLocations(details.path("workLocations"));

                // Convert structured compensation information into display text.
                String salary = formatSalary(details.path("payRangeDetails"));

                /*
                 * Construct the standardized LiveJob DTO using detailed data.
                 *
                 * The detailed location takes precedence over the summary
                 * location. The job URL is also used as the application URL.
                 */
                return new LiveJob(id, "Rippling", title, company,
                        first(detailedLocation, location), employment, salary,
                        description, jobUrl, jobUrl, postedAt);
            }

        } catch (Exception ignored) {

            /*
             * The detail endpoint is optional for successful summary retrieval.
             * If it fails, continue with the summary values instead of
             * discarding the job listing.
             */
        }

        /*
         * Construct a fallback LiveJob DTO using the summary information.
         *
         * Detailed fields that could not be retrieved remain empty or null.
         * The summary's department value is used for the current
         * workplaceType field.
         */
        return new LiveJob(id, "Rippling", title, company, location,
                department, null, "", jobUrl, jobUrl, "");
    }

    /**
     * Extracts and combines location information from a JSON array.
     *
     * <p>For each location, the method first looks for a display name.
     * If no name is available, it constructs a location from the city
     * and country fields.</p>
     *
     * <p>Blank locations are excluded, and duplicate location strings
     * are not added to the result.</p>
     *
     * @param locations JSON array containing location information
     * @return distinct location values separated by semicolons,
     *         or an empty string when no usable locations exist
     */
    private static String readLocations(JsonNode locations) {

        // Return an empty result when the supplied node is not a JSON array.
        if (locations == null || !locations.isArray()) return "";

        // Collection used to store unique, readable location values.
        List<String> values = new ArrayList<>();

        // Process each location entry independently.
        for (JsonNode location : locations) {

            /*
             * Prefer the provider's location display name.
             * Fall back to a value constructed from city and country.
             */
            String value = first(location.path("name").asText(""),
                    join(location.path("city").asText(""),
                            location.path("country").asText("")));

            /*
             * Include only nonblank values that have not already
             * been added to the collection.
             */
            if (!value.isBlank() && !values.contains(value)) values.add(value);
        }

        // Combine distinct locations into one display string.
        return String.join("; ", values);
    }

    /**
     * Formats the first available salary range into a display string.
     *
     * <p>Expects an array of salary range objects and extracts the
     * minimum amount, maximum amount, currency, and payment frequency
     * from the first entry.</p>
     *
     * <p>If the array is missing, empty, or does not contain either
     * salary boundary, the method returns null.</p>
     *
     * @param values JSON array containing salary range information
     * @return formatted salary range, or null when no usable range exists
     */
    private static String formatSalary(JsonNode values) {

        /*
         * Validate the salary structure before attempting to access
         * its first entry.
         */
        if (values == null || !values.isArray() || values.isEmpty()) return null;

        // Use the first available salary range in the response.
        JsonNode range = values.get(0);

        // Extract the lower and upper salary boundaries.
        String min = range.path("rangeStart").asText("");
        String max = range.path("rangeEnd").asText("");

        // Extract the currency associated with the salary range.
        String currency = range.path("currency").asText("");

        // Extract the salary payment frequency when provided.
        String frequency = range.path("frequency").asText("");

        // Return null when neither salary boundary is available.
        if (min.isBlank() && max.isBlank()) return null;

        /*
         * Assemble the salary display value.
         *
         * The range separator is included only when both boundaries
         * are available. Currency and frequency are appended only
         * when their corresponding values are present.
         */
        return min + (min.isBlank() || max.isBlank() ? "" : " - ") + max
                + (currency.isBlank() ? "" : " " + currency)
                + (frequency.isBlank() ? "" : " / " + frequency);
    }

    /**
     * Returns the first nonblank value from the supplied candidates.
     *
     * <p>Values are evaluated in order. The first usable value is
     * trimmed and returned. If no usable value exists, an empty
     * string is returned.</p>
     *
     * @param values candidate text values
     * @return first nonblank trimmed value, or an empty string
     */
    private static String first(String... values) {

        for (String value : values) {
            if (value != null && !value.isBlank()) return value.trim();
        }

        return "";
    }

    /**
     * Combines nonblank text values into a single readable string.
     *
     * <p>Null, empty, and whitespace-only values are excluded.
     * Remaining values are trimmed and separated by blank lines.</p>
     *
     * @param values text values to combine
     * @return combined text separated by two newline characters
     */
    private static String join(String... values) {

        // Temporary collection containing only usable text values.
        List<String> parts = new ArrayList<>();

        // Exclude missing values and normalize surrounding whitespace.
        for (String value : values) {
            if (value != null && !value.isBlank()) parts.add(value.trim());
        }

        // Return the combined values with readable separation.
        return String.join("\n\n", parts);
    }
}
