package com.bo.request.mapper;

import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import org.springframework.stereotype.Component;

@Component
public class RequestMapper {
    public static ServiceRequestDTO toDTO(ServiceRequest request) {
        if (request == null) return null;

        return ServiceRequestDTO.builder()
                .id(request.getId())
                .category(request.getCategory() != null ? request.getCategory().name() : null)
                .assignee(request.getAssignee())
                .status(request.getStatus())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .submittedAt(request.getSubmittedAt())
                .build();
    }
}
