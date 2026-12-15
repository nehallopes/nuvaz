
package com.nuvaz.service;

// StringReader allows the XML parser to read XML content directly from a string.
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import com.nuvaz.dto.LiveJob;

/**
 * Service responsible for retrieving publicly available job listings
 * from Personio career pages through their XML job feed.
 *
 * <p>Supports both the .de and .com Personio career hosts. The service
 * retrieves XML content, parses individual position elements, extracts
 * relevant job information, and maps the results into Nuvaz's
 * standardized LiveJob DTO.</p>
 *
 * <p>XML parser security settings disable document type declarations,
 * external general and parameter entities, and external DTD and schema
 * access. These restrictions help protect against XML External Entity
 * (XXE) vulnerabilities.</p>
 *
 * <p>This service handles external feed retrieval and XML data mapping.
 * It does not directly persist retrieved job listings in the database.</p>
 */
@Service
public class PersonioService {

    /**
     * HTTP client used to retrieve the Personio XML feed.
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
    public PersonioService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Fetches and parses job listings from a Personio career page.
     *
     * <p>The method first attempts to retrieve the XML feed from the
     * .de host. If that request returns no usable XML content, it
     * attempts the corresponding .com host.</p>
     *
     * <p>After retrieving the feed, the method configures a secure XML
     * parser, extracts each position element, validates its identifying
     * fields, and converts valid records into LiveJob DTOs.</p>
     *
     * @param companySlug Personio career-page identifier used in the feed URL
     * @param configuredCompany company display name supplied by application configuration
     * @return list of standardized LiveJob objects retrieved from Personio
     */
    public List<LiveJob> fetchJobs(String companySlug, String configuredCompany) {

        // Collection used to store successfully parsed and mapped job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the company identifier before attempting an HTTP request.
         * A null or blank slug cannot identify a Personio career page.
         */
        if (blank(companySlug)) return jobs;

        /*
         * Attempt to retrieve the XML feed from the German Personio host.
         * If no usable content is returned, attempt the .com host as a fallback.
         */
        String xml = fetchXml(companySlug, "de");
        if (xml == null || xml.isBlank()) xml = fetchXml(companySlug, "com");

        // Stop processing if neither host provides usable XML content.
        if (xml == null || xml.isBlank()) return jobs;

        try {

            /*
             * Create and configure the XML document factory.
             *
             * Security restrictions are applied before creating the parser
             * to prevent XML documents from resolving external entities,
             * DTDs, or schemas.
             */
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            /*
             * Reject DOCTYPE declarations entirely.
             * This prevents XML documents from defining external entities
             * through a document type declaration.
             */
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            // Disable external general entity processing.
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);

            // Disable external parameter entity processing.
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            // Prevent access to external DTD resources.
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");

            // Prevent access to external XML schemas.
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

            /*
             * Create the XML document builder and parse the retrieved content.
             *
             * StringReader provides the XML string as character input,
             * while InputSource supplies it to the document parser.
             */
            var builder = factory.newDocumentBuilder();
            var document = builder.parse(new InputSource(new StringReader(xml)));

            /*
             * Locate all position elements in the parsed XML document.
             * Each position element represents an individual job listing.
             */
            NodeList positions = document.getElementsByTagName("position");

            /*
             * Iterate through the position elements and extract
             * the information required by Nuvaz's LiveJob DTO.
             */
            for (int i = 0; i < positions.getLength(); i++) {

                // Retrieve the current XML node from the position collection.
                Node node = positions.item(i);

                /*
                 * Ensure the current node is an XML Element before
                 * accessing its child elements and text values.
                 */
                if (!(node instanceof Element position)) continue;

                // Extract the provider's identifier for this job listing.
                String id = text(position, "id");

                // Extract the advertised job title.
                String title = text(position, "name");

                /*
                 * Validate the minimum identifying information.
                 * Listings without an ID or title are skipped because
                 * they cannot be reliably identified or displayed.
                 */
                if (blank(id) || blank(title)) continue;

                // Extract the office or location associated with the position.
                String office = text(position, "office");

                // Extract the department associated with the position.
                String department = text(position, "department");

                /*
                 * Determine the employment description using the first
                 * available value between employmentType and schedule.
                 *
                 * The first helper returns the first nonblank value.
                 */
                String employment = first(text(position, "employmentType"),
                        text(position, "schedule"));

                // Extract the job creation or publication date supplied by the feed.
                String createdAt = text(position, "createdAt");

                /*
                 * Extract the job description.
                 *
                 * Personio may provide descriptions as multiple named sections.
                 * The helper combines those sections into a single text value.
                 */
                String description = extractDescriptions(position);

                /*
                 * Construct the public job-page URL using the company slug
                 * and the Personio job identifier.
                 */
                String jobUrl = "https://" + companySlug + ".jobs.personio.de/job/" + id;

                /*
                 * Convert the extracted Personio fields into Nuvaz's
                 * standardized LiveJob DTO.
                 *
                 * The source identifies Personio as the originating platform.
                 * The configured company name is used as the display company.
                 *
                 * The workplaceType field receives the first available
                 * employment or department value, matching the current
                 * implementation.
                 *
                 * Salary is currently set to null because this method
                 * does not extract a salary value.
                 *
                 * The generated job URL is also used as the application URL.
                 */
                jobs.add(new LiveJob(id, "Personio", title, configuredCompany,
                        office, first(employment, department), null,
                        description, jobUrl, jobUrl, createdAt));
            }

        } catch (Exception ex) {

            /*
             * Handle failures during XML parser configuration, parsing,
             * or job extraction without propagating the exception
             * to the calling service.
             *
             * The failure is written to standard error for basic diagnostics.
             */
            System.err.println("Personio XML parsing failed for " + companySlug + ": "
                    + ex.getMessage());
        }

        // Return all successfully parsed and mapped job listings.
        return jobs;
    }

    /**
     * Retrieves the Personio XML feed from a specified career host.
     *
     * <p>Builds the feed URL using the company slug and host suffix,
     * then performs an HTTP GET request through RestClient.</p>
     *
     * <p>If the request fails, the method returns an empty string.
     * This allows the caller to attempt another supported host.</p>
     *
     * @param slug Personio company career-page identifier
     * @param suffix host suffix, such as de or com
     * @return retrieved XML content, or an empty string if retrieval fails
     */
    private String fetchXml(String slug, String suffix) {

        try {

            // Request the English-language XML feed from the specified host.
            return restClient.get()
                    .uri("https://{slug}.jobs.personio.{suffix}/xml?language=en", slug, suffix)
                    .retrieve()
                    .body(String.class);

        } catch (Exception ignored) {

            /*
             * Return an empty value when the request fails.
             * The calling method uses this result to attempt the fallback host.
             */
            return "";
        }
    }

    /**
     * Extracts and combines job-description sections from a Personio position.
     *
     * <p>Searches for jobDescription elements and extracts their name
     * and value fields. Available headings and description values are
     * appended in their original order, separated by blank lines.</p>
     *
     * <p>If no description sections are found, the method falls back
     * to the jobDescriptions element.</p>
     *
     * @param position XML element representing an individual job position
     * @return combined job-description text
     */
    private String extractDescriptions(Element position) {

        // Locate all job-description sections within the current position.
        NodeList descriptions = position.getElementsByTagName("jobDescription");

        // Temporary collection used to assemble the description sections.
        List<String> sections = new ArrayList<>();

        // Process each available description section in document order.
        for (int i = 0; i < descriptions.getLength(); i++) {

            Element section = (Element) descriptions.item(i);

            // Extract the section heading and its associated content.
            String heading = text(section, "name");
            String value = text(section, "value");

            // Preserve a nonblank section heading.
            if (!heading.isBlank()) sections.add(heading);

            // Preserve a nonblank section description.
            if (!value.isBlank()) sections.add(value);
        }

        /*
         * Return the combined sections when at least one usable
         * heading or description value has been extracted.
         */
        if (!sections.isEmpty()) return String.join("\n\n", sections);

        // Fall back to the alternative jobDescriptions element.
        return text(position, "jobDescriptions");
    }

    /**
     * Retrieves the text content of the first matching XML element.
     *
     * <p>Searches the supplied parent element and its descendants
     * for elements matching the requested tag name.</p>
     *
     * <p>If no matching element exists, an empty string is returned.
     * Extracted text is trimmed to remove surrounding whitespace.</p>
     *
     * @param parent XML element in which to search
     * @param tag name of the XML element to retrieve
     * @return trimmed text content of the first matching element,
     *         or an empty string when no match exists
     */
    private static String text(Element parent, String tag) {

        // Locate elements matching the requested tag name.
        NodeList nodes = parent.getElementsByTagName(tag);

        // Return the first matching element's text content when available.
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    /**
     * Determines whether a string is null, empty, or contains only whitespace.
     *
     * @param value string to validate
     * @return true when the supplied value is null or blank
     */
    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Returns the first nonblank value from the supplied candidates.
     *
     * <p>Values are evaluated in their supplied order. The first usable
     * value is trimmed and returned. If no usable value exists,
     * an empty string is returned.</p>
     *
     * @param values candidate text values
     * @return first nonblank trimmed value, or an empty string
     */
    private static String first(String... values) {

        for (String value : values) {
            if (!blank(value)) return value.trim();
        }

        return "";
    }
}
