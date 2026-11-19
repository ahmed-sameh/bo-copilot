package com.bo.request.dto;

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

    private String category;

    private String assignee;

    private String status;

    private Instant createdAt;

    private Instant updatedAt;

    private Instant submittedAt;

}
