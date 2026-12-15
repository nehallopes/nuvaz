
package com.nuvaz.dto;

/**
 * Data Transfer Object (DTO) representing a job listing retrieved
 * from an external job source.
 *
 * <p>This class provides a standardized structure for job information
 * collected from different job platforms and integrated into Nuvaz.</p>
 *
 * <p>Each external provider may use a different data format. The
 * LiveJob DTO provides a consistent Java representation that can
 * be used by the service layer, controller layer, and frontend.</p>
 *
 * <p>This class contains data fields, constructors, getters, and setters.
 * It does not contain business logic or database persistence logic.</p>
 */
public class LiveJob {

    // Unique identifier assigned to the job by its external job platform.
    private String externalId;

    // Name of the external platform or provider from which the job was collected.
    private String source;

    // Job position or role being advertised.
    private String title;

    // Name of the organization offering the job.
    private String company;

    // Geographic location or location description associated with the job.
    private String location;

    // Workplace arrangement, such as Remote, Hybrid, or On-site, when available.
    private String workplaceType;

    // Salary or compensation information provided by the external job source.
    private String salary;

    // Description containing the job responsibilities, requirements, and other details.
    private String description;

    // URL pointing to the original job listing.
    private String jobUrl;

    // URL directing the candidate to the application page.
    private String applyUrl;

    // Date or timestamp associated with when the job was posted.
    // Stored as a String in this DTO rather than a date-specific Java type.
    private String postedAt;

    /**
     * Default no-argument constructor.
     *
     * <p>Allows frameworks such as Jackson to instantiate this DTO
     * during JSON deserialization.</p>
     */
    public LiveJob() {
    }

    /**
     * Parameterized constructor used to initialize a LiveJob object
     * with all available job listing information.
     *
     * @param externalId unique identifier assigned by the external provider
     * @param source external platform or job provider name
     * @param title job position or role
     * @param company organization offering the position
     * @param location geographic location of the job
     * @param workplaceType workplace arrangement
     * @param salary salary or compensation information
     * @param description detailed job description
     * @param jobUrl URL of the original job listing
     * @param applyUrl URL used to apply for the position
     * @param postedAt job posting date or timestamp
     */
    public LiveJob(
            String externalId,
            String source,
            String title,
            String company,
            String location,
            String workplaceType,
            String salary,
            String description,
            String jobUrl,
            String applyUrl,
            String postedAt
    ) {
        this.externalId = externalId;
        this.source = source;
        this.title = title;
        this.company = company;
        this.location = location;
        this.workplaceType = workplaceType;
        this.salary = salary;
        this.description = description;
        this.jobUrl = jobUrl;
        this.applyUrl = applyUrl;
        this.postedAt = postedAt;
    }

    /**
     * Returns the external job identifier.
     *
     * @return external provider's job identifier
     */
    public String getExternalId() {
        return externalId;
    }

    /**
     * Updates the external job identifier.
     *
     * @param externalId identifier assigned by the external provider
     */
    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    /**
     * Returns the name of the external job source.
     *
     * @return external job platform or provider name
     */
    public String getSource() {
        return source;
    }

    /**
     * Updates the external job source.
     *
     * @param source external platform or provider name
     */
    public void setSource(String source) {
        this.source = source;
    }

    /**
     * Returns the job title.
     *
     * @return advertised job position
     */
    public String getTitle() {
        return title;
    }

    /**
     * Updates the job title.
     *
     * @param title advertised job position
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * Returns the company name.
     *
     * @return organization offering the job
     */
    public String getCompany() {
        return company;
    }

    /**
     * Updates the company name.
     *
     * @param company organization offering the job
     */
    public void setCompany(String company) {
        this.company = company;
    }

    /**
     * Returns the job location.
     *
     * @return geographic location or location description
     */
    public String getLocation() {
        return location;
    }

    /**
     * Updates the job location.
     *
     * @param location geographic location or location description
     */
    public void setLocation(String location) {
        this.location = location;
    }

    /**
     * Returns the workplace arrangement.
     *
     * @return workplace type, such as Remote, Hybrid, or On-site
     */
    public String getWorkplaceType() {
        return workplaceType;
    }

    /**
     * Updates the workplace arrangement.
     *
     * @param workplaceType workplace arrangement associated with the job
     */
    public void setWorkplaceType(String workplaceType) {
        this.workplaceType = workplaceType;
    }

    /**
     * Returns the salary or compensation information.
     *
     * @return salary information, if provided by the external source
     */
    public String getSalary() {
        return salary;
    }

    /**
     * Updates the salary or compensation information.
     *
     * @param salary compensation details provided by the job source
     */
    public void setSalary(String salary) {
        this.salary = salary;
    }

    /**
     * Returns the complete job description.
     *
     * @return job responsibilities, qualifications, and other details
     */
    public String getDescription() {
        return description;
    }

    /**
     * Updates the job description.
     *
     * @param description detailed job listing description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Returns the URL of the original job listing.
     *
     * @return original job listing URL
     */
    public String getJobUrl() {
        return jobUrl;
    }

    /**
     * Updates the original job listing URL.
     *
     * @param jobUrl URL pointing to the external job listing
     */
    public void setJobUrl(String jobUrl) {
        this.jobUrl = jobUrl;
    }

    /**
     * Returns the application URL.
     *
     * @return URL where the candidate can apply for the position
     */
    public String getApplyUrl() {
        return applyUrl;
    }

    /**
     * Updates the application URL.
     *
     * @param applyUrl URL directing the candidate to the application page
     */
    public void setApplyUrl(String applyUrl) {
        this.applyUrl = applyUrl;
    }

    /**
     * Returns the job posting date or timestamp.
     *
     * @return posting date or timestamp represented as a String
     */
    public String getPostedAt() {
        return postedAt;
    }

    /**
     * Updates the job posting date or timestamp.
     *
     * @param postedAt posting date or timestamp
     */
    public void setPostedAt(String postedAt) {
        this.postedAt = postedAt;
    }
}
