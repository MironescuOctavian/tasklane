package com.octavianmironescu.tasklane.activity;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {

    List<ActivityEvent> findByBoardIdOrderByCreatedAtDesc(UUID boardId, Limit limit);
}
