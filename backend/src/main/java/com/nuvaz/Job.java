package com.nuvaz;

import jakarta.persistence.*;

@Entity
public class Job {

    private String title;
    private String company;
    private String location;
    private double salary;
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Job() {
    }

    public Job(String title, String company, String location, double  salary) {
        this.title = title;
        this.company = company;
        this.location = location;
        this.salary = salary;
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

    public double getSalary() {
        return salary;
    }

    public void setSalary(double salary) {
        this.salary = salary;
    }
    
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
    
    @Override
    public String toString() {
        return "Job Title: " + title
            + ", Company: " + company
            + ", Location: " + location
            + ", Salary: " + salary;
    }
}
