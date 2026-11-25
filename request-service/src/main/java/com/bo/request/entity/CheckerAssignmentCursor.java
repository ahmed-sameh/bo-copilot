package com.bo.request.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** The single row that remembers which CHECKER received the last request (round-robin position). */
@Entity
@Table(name = "checker_assignment_cursor")
@Getter
@Setter
@NoArgsConstructor
public class CheckerAssignmentCursor {

    public static final short SINGLETON_ID = 1;

    @Id
    @Column(name = "id")
    private Short id;

    @Column(name = "last_assigned_username")
    private String lastAssignedUsername;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
