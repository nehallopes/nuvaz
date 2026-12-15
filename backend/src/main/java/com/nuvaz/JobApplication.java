
package com.nuvaz;

// JPA annotations used to map this class to a relational database table.
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Represents a candidate's application for a job in the Nuvaz platform.
 *
 * <p>This class is a JPA entity mapped to the job_applications database table.
 * It stores the applicant's basic contact information, resume reference,
 * and the identifier of the job associated with the application.</p>
 *
 * <p>The primary key is generated automatically by the database when
 * a new application record is persisted.</p>
 *
 * <p>This entity represents the application data stored by Nuvaz.
 * Application submission rules and persistence operations are handled
 * by the corresponding service and repository layers.</p>
 */
@Entity
@Table(name = "job_applications")
public class JobApplication {

    /**
     * Unique database identifier for this application record.
     *
     * <p>Acts as the primary key and is generated automatically
     * using the database identity strategy.</p>
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Name of the person submitting the job application.
     */
    private String applicantName;

    /**
     * Email address associated with the applicant.
     */
    private String email;

    /**
     * Reference to the applicant's resume.
     *
     * <p>Stores a resume link rather than the resume file itself.</p>
     */
    private String resumeLink;

    /**
     * Identifier of the job associated with this application.
     *
     * <p>Stores the job ID as a Long value. This field is not explicitly
     * mapped as a JPA relationship in the current implementation.</p>
     */
    private Long jobId;

    /**
     * Default constructor required by JPA.
     *
     * <p>Allows the persistence provider to instantiate the entity
     * when loading application records from the database.</p>
     */
    public JobApplication() {
    }

    /**
     * Retrieves the database identifier of the application.
     *
     * @return application ID, or null before persistence
     */
    public Long getId() {
        return id;
    }

    /**
     * Retrieves the applicant's name.
     *
     * @return applicant name
     */
    public String getApplicantName() {
        return applicantName;
    }

    /**
     * Updates the applicant's name.
     *
     * @param applicantName name of the applicant
     */
    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    /**
     * Retrieves the applicant's email address.
     *
     * @return applicant email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Updates the applicant's email address.
     *
     * @param email applicant email address
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Retrieves the applicant's resume reference.
     *
     * @return resume URL or reference
     */
    public String getResumeLink() {
        return resumeLink;
    }

    /**
     * Updates the applicant's resume reference.
     *
     * @param resumeLink URL or reference to the applicant's resume
     */
    public void setResumeLink(String resumeLink) {
        this.resumeLink = resumeLink;
    }

    /**
     * Retrieves the identifier of the job associated with this application.
     *
     * @return associated job ID
     */
    public Long getJobId() {
        return jobId;
    }

    /**
     * Updates the identifier of the associated job.
     *
     * @param jobId database identifier of the associated job
     */
    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }
}
