package com.gaurav.jarvis.advancededitor.persistence.repository;

import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdvancedEditJobRepository extends JpaRepository<AdvancedEditJobEntity, String> {

    List<AdvancedEditJobEntity> findTop50ByOrderByCreatedAtDesc();

    long countByStatusIn(List<String> statuses);
}
