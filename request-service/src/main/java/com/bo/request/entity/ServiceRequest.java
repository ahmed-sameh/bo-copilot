package com.bo.request.entity;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "service_requests")
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ServiceRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "category")
    private RequestCategory category;

    @Column(name = "assignee")
    private String assignee;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private RequestStatus status;

//    @JdbcTypeCode(SqlTypes.JSON)
//    @Column(nullable = false, columnDefinition = "jsonb")
//    @Builder.Default
//    private Map<String, Object> details = new HashMap<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "submitted_at", nullable = true)
    private Instant submittedAt;

    @Column(name = "notes")
    private String notes;
}
