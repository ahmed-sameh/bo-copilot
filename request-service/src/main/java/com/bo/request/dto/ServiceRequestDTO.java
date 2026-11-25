package com.bo.request.dto;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceRequestDTO {

    private String id;

    private RequestCategory category;

    private String createdBy;

    private String assignee;

    private RequestStatus status;

    private Instant createdAt;

    private Instant updatedAt;

    private Instant submittedAt;

    private String nid;

    // Category-specific [optional fields depending on category]
    private Long accountNumber;

    private String customerName;

    private Long commercialRegisterNumber;

}
