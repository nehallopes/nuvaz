
package com.nuvaz.dto;

public class LiveJob {

    private String externalId;
    private String source;
    private String title;
    private String company;
    private String location;
    private String workplaceType;
    private String salary;
    private String description;
    private String jobUrl;
    private String applyUrl;
    private String postedAt;

    public LiveJob() {
    }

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

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getWorkplaceType() {
        return workplaceType;
    }

    public void setWorkplaceType(String workplaceType) {
        this.workplaceType = workplaceType;
    }

    public String getSalary() {
        return salary;
    }

    public void setSalary(String salary) {
        this.salary = salary;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getJobUrl() {
        return jobUrl;
    }

    public void setJobUrl(String jobUrl) {
        this.jobUrl = jobUrl;
    }

    public String getApplyUrl() {
        return applyUrl;
    }

    public void setApplyUrl(String applyUrl) {
        this.applyUrl = applyUrl;
    }

    public String getPostedAt() {
        return postedAt;
    }

    public void setPostedAt(String postedAt) {
        this.postedAt = postedAt;
    }
}
