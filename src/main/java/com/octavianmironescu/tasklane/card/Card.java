package com.octavianmironescu.tasklane.card;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "board_id", nullable = false)
    private UUID boardId;

    @Column(name = "column_id", nullable = false)
    private UUID columnId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false)
    private long position;

    @Column(name = "assignee_id")
    private UUID assigneeId;

    /**
     * Optimistic locking. Clients send back the version they last saw; if someone else saved in
     * between, the request is rejected with 409 instead of silently overwriting their change.
     */
    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Card() {
    }

    public Card(UUID boardId, UUID columnId, String title, String description, long position) {
        this.boardId = boardId;
        this.columnId = columnId;
        this.title = title.strip();
        this.description = description;
        this.position = position;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void edit(String title, String description, UUID assigneeId) {
        this.title = title.strip();
        this.description = description;
        this.assigneeId = assigneeId;
        this.updatedAt = Instant.now();
    }

    public void moveTo(UUID columnId, long position) {
        this.columnId = columnId;
        this.position = position;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getBoardId() {
        return boardId;
    }

    public UUID getColumnId() {
        return columnId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public long getPosition() {
        return position;
    }

    public UUID getAssigneeId() {
        return assigneeId;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
