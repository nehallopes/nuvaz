package com.nuvaz.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nuvaz.Job;

public interface JobRepository extends JpaRepository<Job, Long> {

}