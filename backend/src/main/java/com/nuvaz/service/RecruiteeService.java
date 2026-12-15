
package com.nuvaz.service;

// Collections used to store retrieved job listings and assemble text values.
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.nuvaz.dto.LiveJob;

import tools.jackson.databind.JsonNode;

/**
 * Service responsible for retrieving published job offers
 * from Recruitee-hosted company career sites.
 *
 * <p>Communicates with Recruitee's career-site offers API,
 * extracts job information from the JSON response, and converts
 * each valid offer into Nuvaz's standardized LiveJob DTO.</p>
 *
 * <p>An optional Careers API token can be configured through
 * application properties. When supplied, the token is included
 * in the request using HTTP Bearer authentication.</p>
 *
 * <p>This service handles external API communication and data mapping.
 * It does not directly persist retrieved job listings in the database.</p>
 */
@Service
public class RecruiteeService {

    /**
     * HTTP client used to send requests to Recruitee's API.
     */
    private final RestClient restClient;

    /**
     * Optional API token used for authenticated Recruitee requests.
     *
     * <p>The token is read from the nuvaz.jobs.recruitee-token
     * application property. If the property is not configured,
     * an empty string is used.</p>
     */
    @Value("${nuvaz.jobs.recruitee-token:}")
    private String careersApiToken;

    /**
     * Constructs the service using an injected RestClient builder.
     *
     * <p>Spring supplies the builder, allowing this service to create
     * an HTTP client using the application's configured client settings.</p>
     *
     * @param builder Spring-managed builder used to create the HTTP client
     */
    public RecruiteeService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Fetches published job offers from a Recruitee company career site.
     *
     * <p>Sends a GET request to the company's offers endpoint,
     * optionally including Bearer authentication when a token
     * has been configured.</p>
     *
     * <p>The method validates the response structure, extracts
     * relevant job fields, and maps valid offers into LiveJob DTOs.</p>
     *
     * <p>Offers without an identifier or title are skipped.
     * If the request or processing fails, the method returns
     * the successfully collected results or an empty list.</p>
     *
     * @param companySlug Recruitee company identifier used in the API URL
     * @param configuredCompany company display name supplied by application configuration
     * @return list of standardized LiveJob objects retrieved from Recruitee
     */
    public List<LiveJob> fetchJobs(String companySlug, String configuredCompany) {

        // Collection used to store successfully retrieved and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the company identifier before making an external API request.
         * A missing or blank slug cannot identify a Recruitee career site.
         */
        if (companySlug == null || companySlug.isBlank()) return jobs;

        try {

            /*
             * Send a GET request to the Recruitee career-site offers endpoint.
             *
             * {slug} is a URI template variable replaced with companySlug.
             * The headers callback applies optional authentication.
             */
            JsonNode response = restClient.get()
                    .uri("https://{slug}.recruitee.com/api/offers/", companySlug)
                    .headers(headers -> addToken(headers))
                    .retrieve()
                    .body(JsonNode.class);

            /*
             * Extract the offers property from the response.
             *
             * Validate that the property exists and contains a JSON array
             * before attempting to iterate over the returned records.
             */
            JsonNode offers = response == null ? null : response.path("offers");
            if (offers == null || !offers.isArray()) return jobs;

            /*
             * Iterate through the published offers returned by Recruitee.
             * Each offer is mapped independently into the common LiveJob format.
             */
            for (JsonNode offer : offers) {

                // Extract the unique identifier assigned to the job offer.
                String id = offer.path("id").asText("");

                // Extract the advertised job title.
                String title = offer.path("title").asText("");

                /*
                 * Validate the minimum identifying information.
                 * Offers without an ID or title are skipped.
                 */
                if (id.isBlank() || title.isBlank()) continue;

                /*
                 * Determine the company display name.
                 *
                 * Prefer the company name returned by Recruitee.
                 * Fall back to the configured company name when unavailable.
                 */
                String company = first(offer.path("company").path("name").asText(""),
                        configuredCompany);

                /*
                 * Determine the job location.
                 *
                 * Prefer the primary location field.
                 * If it is unavailable, construct a location from
                 * the city and country code fields.
                 */
                String location = first(offer.path("location").asText(""),
                        join(offer.path("city").asText(""), offer.path("country_code").asText("")));

                /*
                 * Determine the workplace arrangement.
                 *
                 * Remote takes precedence over hybrid when both flags
                 * are true. If neither flag is true, the value is blank.
                 */
                String workplace = offer.path("remote").asBoolean(false) ? "Remote"
                        : offer.path("hybrid").asBoolean(false) ? "Hybrid" : "";

                // Extract the employment classification supplied by Recruitee.
                String employment = offer.path("employment_type_code").asText("");

                /*
                 * Combine the available job description and requirements.
                 *
                 * Nonblank values are separated by blank lines to preserve
                 * readability in the resulting description string.
                 */
                String description = join(offer.path("description").asText(""),
                        offer.path("requirements").asText(""));

                // Convert the structured salary information into display text.
                String salary = formatSalary(offer.path("salary"));

                // Extract the public career-site URL for the job offer.
                String jobUrl = offer.path("careers_url").asText("");

                /*
                 * Extract the direct application URL when available.
                 * Fall back to the career-site job URL if no separate
                 * application URL is provided.
                 */
                String applyUrl = first(offer.path("careers_apply_url").asText(""), jobUrl);

                // Extract the publication timestamp supplied by Recruitee.
                String postedAt = offer.path("published_at").asText("");

                /*
                 * Convert the provider-specific offer into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The source identifies Recruitee as the originating platform.
                 * Workplace arrangement takes precedence over employment type
                 * when determining the current workplaceType value.
                 */
                jobs.add(new LiveJob(id, "Recruitee", title, company, location,
                        first(workplace, employment), salary, description,
                        jobUrl, applyUrl, postedAt));
            }

        } catch (Exception ex) {

            /*
             * Handle failures during the external API request or response
             * processing without propagating the exception to the caller.
             *
             * The error is written to standard error for basic diagnostics.
             */
            System.err.println("Recruitee fetch failed for " + companySlug + ": " + ex.getMessage());
        }

        // Return all successfully retrieved and mapped job listings.
        return jobs;
    }

    /**
     * Adds Bearer authentication to an HTTP request when an API token
     * has been configured.
     *
     * <p>If the token is null or blank, no Authorization header is added.
     * The token is trimmed before being applied to avoid surrounding
     * whitespace in the configured value.</p>
     *
     * @param headers HTTP headers belonging to the outgoing request
     */
    private void addToken(HttpHeaders headers) {

        // Apply authentication only when a usable token is configured.
        if (careersApiToken != null && !careersApiToken.isBlank()) {

            // Set the Authorization header using the Bearer authentication scheme.
            headers.setBearerAuth(careersApiToken.trim());
        }
    }

    /**
     * Formats structured salary information into a readable text value.
     *
     * <p>Extracts the minimum and maximum amounts, currency, and payment
     * period from the supplied salary JSON object.</p>
     *
     * <p>Unavailable or nonpositive salary amounts are omitted.
     * If neither amount is available, the method returns null.</p>
     *
     * @param salary JSON object containing salary information
     * @return formatted salary text, or null when no usable amount exists
     */
    private static String formatSalary(JsonNode salary) {

        /*
         * Return null when the salary node is missing.
         * This distinguishes unavailable salary information from
         * a formatted salary value.
         */
        if (salary == null || salary.isMissingNode()) return null;

        // Extract the minimum and maximum salary amounts.
        double min = salary.path("min").asDouble(0);
        double max = salary.path("max").asDouble(0);

        /*
         * If neither amount is positive, there is no usable salary
         * range to display.
         */
        if (min <= 0 && max <= 0) return null;

        // Extract the currency code or label when supplied.
        String currency = salary.path("currency").asText("");

        // Extract the salary payment period when supplied.
        String period = salary.path("period").asText("");

        /*
         * Build the display value using the available salary components.
         *
         * The range separator is included only when both amounts exist.
         * Currency and payment period are appended only when available.
         */
        return (min > 0 ? String.valueOf(min) : "")
                + (min > 0 && max > 0 ? " - " : "")
                + (max > 0 ? String.valueOf(max) : "")
                + (currency.isBlank() ? "" : " " + currency)
                + (period.isBlank() ? "" : " / " + period);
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
     * Combines nonblank text values into a single string.
     *
     * <p>Null, empty, and whitespace-only values are excluded.
     * Remaining values are trimmed and separated by two newline
     * characters, making the helper suitable for combining
     * description sections or location components.</p>
     *
     * @param values text values to combine
     * @return combined text with blank-line separators
     */
    private static String join(String... values) {

        // Temporary collection containing only usable text values.
        List<String> parts = new ArrayList<>();

        // Exclude missing values and normalize surrounding whitespace.
        for (String value : values) {
            if (value != null && !value.isBlank()) parts.add(value.trim());
        }

        // Join the remaining values while preserving readable separation.
        return String.join("\n\n", parts);
    }
}
