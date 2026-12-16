package com.octavianmironescu.tasklane.board;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BoardRepository extends JpaRepository<Board, UUID> {

    List<Board> findByWorkspaceIdOrderByCreatedAt(UUID workspaceId);

    /**
     * SELECT ... FOR UPDATE on the board row. Operations that change ordering (add/move/delete
     * cards, add columns) take this lock, so two people dropping a card into the same slot at the
     * same moment are handled one after the other instead of both getting the same position.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Board b where b.id = :id")
    Optional<Board> lockById(UUID id);
}
