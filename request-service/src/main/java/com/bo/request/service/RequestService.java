package com.bo.request.service;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.mapper.RequestMapper;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.utilities.ServiceRequestValidator;
import jakarta.persistence.EntityNotFoundException;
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

        ServiceRequestValidator.validateRequiredFields(requestDTO);

        Instant now = Instant.now();
        RequestCategory category = requestDTO.getCategory();

        ServiceRequest entity = builder()
                .category(requestDTO.getCategory())
                .assignee(requestDTO.getAssignee())
                .status(RequestStatus.DRAFT)
                .createdAt(now)
                .updatedAt(now)
                .submittedAt(now)
                .build();

        ServiceRequest saved = requestRepository.save(entity);

        return ServiceRequestDTO.builder()
                .id(saved.getId())
                .category(saved.getCategory())
                .assignee(saved.getAssignee())
//                .nid(saved.getNid())
//                .accountNumber(saved.getAccountNumber())
//                .customerName(saved.getCustomerName())
//                .commercialRegisterNumber(saved.getCommercialRegisterNumber())
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .updatedAt(saved.getUpdatedAt())
                .submittedAt(saved.getSubmittedAt())
                .build();
    }

    public ServiceRequestDTO getRequestById(String id) {
        ServiceRequest entity = requestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Service request not found with id: " + id));

        return ServiceRequestDTO.builder()
                .id(entity.getId())
                .category(entity.getCategory())
                .assignee(entity.getAssignee())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .submittedAt(entity.getSubmittedAt())
                .build();
    }


}
