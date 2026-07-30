package com.gaurav.jarvis.persistence.repository;

import com.gaurav.jarvis.persistence.entity.GeneratedImageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeneratedImageRepository extends JpaRepository<GeneratedImageEntity, String> {
    List<GeneratedImageEntity> findTop100ByOrderByCreatedAtDesc();
}
