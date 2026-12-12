package com.project.cyberassistant.document.repository;

import com.project.cyberassistant.document.entity.IngestionJob;
import com.project.cyberassistant.document.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IngestionJobRepository extends JpaRepository<IngestionJob, UUID> {

    Optional<IngestionJob> findTopByOrderByStartedAtDesc();

    boolean existsByStatus(JobStatus status);

    List<IngestionJob> findByStatusIn(Collection<JobStatus> statuses);
}
