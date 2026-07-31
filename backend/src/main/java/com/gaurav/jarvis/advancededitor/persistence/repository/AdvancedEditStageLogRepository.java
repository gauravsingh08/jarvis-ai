package com.gaurav.jarvis.advancededitor.persistence.repository;

import com.gaurav.jarvis.advancededitor.persistence.entity.AdvancedEditStageLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdvancedEditStageLogRepository extends JpaRepository<AdvancedEditStageLogEntity, Long> {

    List<AdvancedEditStageLogEntity> findByJobIdOrderByCreatedAtAscIdAsc(String jobId);
}
