package com.octavianmironescu.tasklane.card;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardRepository extends JpaRepository<Card, UUID> {

    List<Card> findByBoardIdOrderByPosition(UUID boardId);

    List<Card> findByColumnIdOrderByPosition(UUID columnId);
}
