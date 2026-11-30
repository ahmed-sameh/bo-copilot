package com.bo.audit.model;

import com.bo.common.enums.AuditActionType;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Data;

import java.time.Instant;

@Entity
@Data
@Table(name = "audit_log")
@NoArgsConstructor
public class Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false)
    private String requestId;

    @Column(name = "user_name", nullable = false)
    private String userName;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditActionType action;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode request;   // or Map<String, Object> / a JsonNode

    @Column(name = "issued_time", nullable = false)
    private Instant issuedTime;

    public Audit(String requestId,
                 String userName,
                 String userId,
                 AuditActionType action,
                 JsonNode requestDetails,
                 Instant issuedTime) {
        this.requestId = requestId;
        this.userName = userName;
        this.userId = userId;
        this.action = action;
        this.request = requestDetails;
        this.issuedTime = issuedTime;
    }
}
