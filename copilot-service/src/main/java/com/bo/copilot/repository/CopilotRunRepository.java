package com.bo.copilot.repository;

import com.bo.copilot.entity.CopilotRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CopilotRunRepository extends JpaRepository<CopilotRun, UUID> {

    List<CopilotRun> findTop50ByUsernameOrderByCreatedAtDesc(String username);

    List<CopilotRun> findTop100ByOrderByCreatedAtDesc();
}
