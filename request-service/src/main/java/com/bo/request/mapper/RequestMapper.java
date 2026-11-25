package com.bo.request.mapper;

import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.RequestDetails;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import org.springframework.stereotype.Component;

@Component
public class RequestMapper {
    public static ServiceRequestDTO toDTO(ServiceRequest request) {
        if (request == null) return null;
        RequestDetails details = request.getDetails();

        return ServiceRequestDTO.builder()
                .id(request.getId())
                .category(request.getCategory() != null ? request.getCategory() : null)
                .createdBy(request.getCreatedBy())
                .assignee(request.getAssignee())
                .accountNumber(details != null ? details.getAccountNumber() : null)
                .nid(details != null ? details.getNid() : null)
                .customerName(details != null ? details.getCustomerName() : null)
                .commercialRegisterNumber(details != null ? details.getCommercialRegisterNumber() : null)
                .status(request.getStatus())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .submittedAt(request.getSubmittedAt())
                .build();
    }

    public static RequestDetails toDetails(RequestBodyDTO dto) {
            if (dto == null) {
                return null;
            }
            return RequestDetails.builder()
                .nid(dto.getNid())
                .accountNumber(dto.getAccountNumber())
                .customerName(dto.getCustomerName())
                .commercialRegisterNumber(dto.getCommercialRegisterNumber())
                .build();
    }
}
