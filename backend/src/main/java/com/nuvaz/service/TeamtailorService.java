
package com.nuvaz.service;

// Used to read XML response content as a character stream.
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
 * Service responsible for retrieving publicly available job postings
 * from Teamtailor career sites through their RSS feed.
 *
 * <p>The service requests the jobs.rss endpoint from a configured
 * careers hostname, parses the returned XML document, and extracts
 * the available job information.</p>
 *
 * <p>Each valid RSS item is converted into Nuvaz's standardized
 * LiveJob DTO so that job listings from Teamtailor can be handled
 * consistently with listings from other supported providers.</p>
 *
 * <p>The careers hostname may use the standard Teamtailor domain
 * or a company's custom careers domain.</p>
 *
 * <p>This service is responsible for external data retrieval and
 * transformation. It does not directly persist job listings
 * or submit job applications.</p>
 */
@Service
public class TeamtailorService {

    /**
     * HTTP client used to communicate with Teamtailor career sites.
     */
    private final RestClient restClient;

    /**
     * Constructs the service using Spring's configured RestClient builder.
     *
     * @param builder Spring-managed builder used to create the HTTP client
     */
    public TeamtailorService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    /**
     * Retrieves and parses published job postings from a Teamtailor RSS feed.
     *
     * <p>The method normalizes and validates the supplied careers hostname,
     * retrieves the jobs.rss XML document, and extracts individual job items.</p>
     *
     * <p>Each item is checked for a usable identifier and title before
     * being converted into a LiveJob DTO. Items that do not contain
     * these required values are skipped.</p>
     *
     * <p>The XML parser is configured to restrict document type declarations
     * and external entity access, reducing the risk of XML External Entity
     * (XXE) attacks when processing externally supplied XML.</p>
     *
     * @param careersHost full careers hostname, such as company.teamtailor.com
     *                    or a custom careers domain
     * @param configuredCompany configured company display name used in job records
     * @return list of standardized LiveJob objects retrieved from the RSS feed
     */
    public List<LiveJob> fetchJobs(String careersHost, String configuredCompany) {

        // Collection used to store successfully parsed job listings.
        List<LiveJob> jobs = new ArrayList<>();

        /*
         * Validate the careers hostname before constructing the feed URL.
         * A missing or blank hostname cannot identify the target career site.
         */
        if (careersHost == null || careersHost.isBlank()) return jobs;

        /*
         * Normalize the supplied hostname:
         *
         * 1. Remove leading and trailing whitespace.
         * 2. Remove an optional HTTP or HTTPS scheme.
         * 3. Remove trailing slashes.
         *
         * The resulting value is used to construct the HTTPS RSS endpoint.
         */
        String host = careersHost.trim().replaceFirst("^https?://", "")
                .replaceAll("/+$", "");

        /*
         * Reject values containing additional path segments or user-info.
         * This method expects a hostname rather than a complete URL path.
         */
        if (host.contains("/") || host.contains("@")) return jobs;

        try {

            /*
             * Retrieve the public Teamtailor RSS feed.
             *
             * The response is received as a String because the feed
             * contains XML rather than a JSON response.
             */
            String xml = restClient.get().uri("https://" + host + "/jobs.rss")
                    .retrieve().body(String.class);

            // Stop processing when the feed response is unavailable or empty.
            if (xml == null || xml.isBlank()) return jobs;

            /*
             * Configure the XML parser with security restrictions.
             *
             * Disallowing DOCTYPE declarations and external entity access
             * helps prevent XML External Entity (XXE) processing.
             */
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            // Prevent document type declarations from being processed.
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);

            // Disable external general entities.
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);

            // Disable external parameter entities.
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

            // Prevent access to external DTD resources.
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");

            // Prevent access to external XML schema resources.
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

            /*
             * Create the XML document builder and parse the feed.
             *
             * StringReader allows the XML response already held in memory
             * to be supplied directly to the parser.
             */
            var builder = factory.newDocumentBuilder();
            var document = builder.parse(new InputSource(new StringReader(xml)));

            /*
             * Retrieve all XML elements named item.
             * Each RSS item represents an individual job posting.
             */
            NodeList items = document.getElementsByTagName("item");

            // Process every job item returned in the RSS document.
            for (int i = 0; i < items.getLength(); i++) {

                Node node = items.item(i);

                /*
                 * Ensure the current XML node is an Element before
                 * attempting to extract its child elements.
                 */
                if (!(node instanceof Element item)) continue;

                // Extract standard RSS fields.
                String title = childText(item, "title");
                String link = childText(item, "link");
                String guid = childText(item, "guid");

                /*
                 * Determine a stable external identifier.
                 * Prefer the RSS GUID and fall back to the job link.
                 */
                String id = first(guid, link);

                /*
                 * Skip records without an identifier or title.
                 * These fields are required to create a usable job listing.
                 */
                if (id.isBlank() || title.isBlank()) continue;

                // Extract the job description from the RSS item.
                String description = childText(item, "description");

                // Extract the publication date supplied by the RSS feed.
                String postedAt = childText(item, "pubDate");

                // Extract the provider's remote-work designation.
                String remote = childText(item, "remoteStatus");

                /*
                 * Extract the job location.
                 *
                 * Teamtailor feeds may use namespace-qualified elements.
                 * Prefer the location element and fall back to name.
                 */
                String location = first(
                        findNamespacedText(item, "location"),
                        findNamespacedText(item, "name")
                );

                // Extract the department when the feed provides it.
                String department = findNamespacedText(item, "department");

                /*
                 * Convert the RSS item into Nuvaz's standardized LiveJob DTO.
                 *
                 * The configured company name is used because this RSS
                 * mapping does not extract a separate company-name field.
                 *
                 * The workplaceType field prefers remoteStatus and falls
                 * back to department when no remote value is available.
                 *
                 * Salary is currently unavailable in this implementation.
                 * The RSS job link is used for both jobUrl and applyUrl.
                 */
                jobs.add(new LiveJob(
                        id,
                        "Teamtailor",
                        title,
                        configuredCompany,
                        location,
                        first(remote, department),
                        null,
                        description,
                        link,
                        link,
                        postedAt
                ));
            }

        } catch (Exception ex) {

            /*
             * Handle failures during HTTP retrieval or XML processing.
             * Any job listings collected before the failure remain
             * available in the result collection.
             */
            System.err.println("Teamtailor feed failed for " + host + ": " + ex.getMessage());
        }

        // Return all successfully parsed job listings.
        return jobs;
    }

    /**
     * Extracts the text content of a named child element.
     *
     * <p>Uses the supplied element tag name to locate matching descendants
     * and returns the text content of the first match.</p>
     *
     * <p>Returns an empty string when no matching element exists.</p>
     *
     * @param parent XML element to search
     * @param tag element name to locate
     * @return trimmed text content of the first matching element,
     *         or an empty string
     */
    private static String childText(Element parent, String tag) {

        // Locate elements matching the requested tag name.
        NodeList nodes = parent.getElementsByTagName(tag);

        // Return the first matching element's text content when available.
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    /**
     * Extracts text from an XML element using its namespace-independent local name.
     *
     * <p>Namespace prefixes can differ between XML documents.
     * Searching by local name allows this helper to locate an element
     * without depending on a particular namespace prefix.</p>
     *
     * <p>The wildcard namespace matches the requested local name
     * regardless of the namespace URI.</p>
     *
     * @param parent XML element to search
     * @param localName namespace-independent element name
     * @return trimmed text content of the first matching element,
     *         or an empty string
     */
    private static String findNamespacedText(Element parent, String localName) {

        // Search for the requested local name across XML namespaces.
        NodeList nodes = parent.getElementsByTagNameNS("*", localName);

        // Return the first matching element's text content when available.
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    /**
     * Returns the first nonblank value from the supplied candidates.
     *
     * <p>Values are evaluated in their original order.
     * Null and whitespace-only values are ignored.</p>
     *
     * <p>The selected value is trimmed before being returned.
     * If no usable value exists, an empty string is returned.</p>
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
}
