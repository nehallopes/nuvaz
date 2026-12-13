
package com.nuvaz.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nuvaz.entity.StoredLiveJob;

public interface StoredLiveJobRepository
        extends JpaRepository<StoredLiveJob, Long> {

    Optional<StoredLiveJob> findBySourceAndExternalId(
            String source,
            String externalId
    );
}

