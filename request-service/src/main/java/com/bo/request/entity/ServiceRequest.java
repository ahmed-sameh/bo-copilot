package com.bo.request.entity;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.RequestDetails;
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

    /** username of the MAKER who created the request */
    @Column(name = "created_by")
    private String createdBy;

    /** username of the CHECKER assigned by round robin; null while waiting for one */
    @Column(name = "assignee")
    private String assignee;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private RequestStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private RequestDetails details;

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
