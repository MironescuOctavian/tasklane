package com.octavianmironescu.tasklane.workspace;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {

    @Query("""
            select w from Workspace w
            where w.id in (select m.workspaceId from WorkspaceMember m where m.userId = :userId)
            order by w.createdAt
            """)
    List<Workspace> findAllForMember(UUID userId);
}
