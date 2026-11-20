package com.bo.request.service;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.mapper.RequestMapper;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.utilities.ServiceRequestValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

import static com.bo.request.entity.ServiceRequest.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class RequestService {
    private final ServiceRequestRepository requestRepository;


    public List<ServiceRequestDTO> getAllRequests(String assignee, String status) {
        List<ServiceRequest> requests = requestRepository.findAllByStatusAndAssignee(status, assignee);
        return requests
                .stream()
                .map(RequestMapper::toDTO)
                .toList();
    }

    @Transactional
    public ServiceRequestDTO createRequest(ServiceRequestDTO requestDTO) {

        Instant now = Instant.now();
        ServiceRequestValidator.validateRequiredFields(requestDTO);

        ServiceRequest entity = builder()
                .category(requestDTO.getCategory() != null
                        ? RequestCategory.valueOf(requestDTO.getCategory().trim().toUpperCase())
                        : null)
                .assignee(requestDTO.getAssignee())
                .status(RequestStatus.DRAFT)
                .createdAt(now)
                .updatedAt(now)
                .submittedAt(now)
                .build();

        ServiceRequest saved = requestRepository.save(entity);

        return ServiceRequestDTO.builder()
                .id(saved.getId())
                .category(saved.getCategory() != null ? saved.getCategory().name() : null)
                .assignee(saved.getAssignee())
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .updatedAt(saved.getUpdatedAt())
                .submittedAt(saved.getSubmittedAt())
                .build();
    }

}
