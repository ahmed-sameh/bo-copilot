package com.bo.request.service;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.RequestDetails;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.exception.RequestNotFoundException;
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
    public ServiceRequestDTO createRequest(RequestBodyDTO requestDTO, String username) {

        ServiceRequestValidator.validateRequiredFields(requestDTO);
        Instant now = Instant.now();

        ServiceRequest entity = builder()
                .category(requestDTO.getCategory())
                .assignee(username)
                .details(RequestMapper.toDetails(requestDTO))
                .status(RequestStatus.DRAFT)
                .createdAt(now)
                .updatedAt(now)
                .submittedAt(null)
                .build();

        ServiceRequest saved = requestRepository.save(entity);
        RequestDetails details = saved.getDetails();

        return ServiceRequestDTO.builder()
                .id(saved.getId())
                .category(saved.getCategory())
                .assignee(saved.getAssignee())
                .nid(details != null ? details.getNid() : null)
                .accountNumber(details != null ? details.getAccountNumber() : null)
                .customerName(details != null ? details.getCustomerName() : null)
                .commercialRegisterNumber(details != null ? details.getCommercialRegisterNumber() : null)
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .updatedAt(saved.getUpdatedAt())
                .submittedAt(null)
                .build();
    }

    @Transactional
    public ServiceRequestDTO updateRequest(String id, RequestBodyDTO requestDTO) {
        ServiceRequestValidator.validateRequiredFields(requestDTO);
        ServiceRequest request = requestRepository.findById(id).orElseThrow(() -> new RequestNotFoundException(id));

        request.setCategory(requestDTO.getCategory());
        request.setDetails(RequestMapper.toDetails(requestDTO));
        request.setStatus(requestDTO.getStatus());
        request.setUpdatedAt(Instant.now());

        ServiceRequest saved = requestRepository.save(request);
        RequestDetails details = saved.getDetails();

        return ServiceRequestDTO.builder()
                .id(saved.getId())
                .category(saved.getCategory())
                .assignee(saved.getAssignee())
                .nid(details != null ? details.getNid() : null)
                .accountNumber(details != null ? details.getAccountNumber() : null)
                .customerName(details != null ? details.getCustomerName() : null)
                .commercialRegisterNumber(details != null ? details.getCommercialRegisterNumber() : null)
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .updatedAt(saved.getUpdatedAt())
                .submittedAt(saved.getSubmittedAt())
                .build();
    }

    public ServiceRequestDTO getRequestById(String id) {
        ServiceRequest entity = requestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Service request not found with id: " + id));
        RequestDetails details = entity.getDetails();

        return ServiceRequestDTO.builder()
                .id(entity.getId())
                .category(entity.getCategory())
                .assignee(entity.getAssignee())
                .nid(details != null ? details.getNid() : null)
                .accountNumber(details != null ? details.getAccountNumber() : null)
                .customerName(details != null ? details.getCustomerName() : null)
                .commercialRegisterNumber(details != null ? details.getCommercialRegisterNumber() : null)
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .submittedAt(entity.getSubmittedAt())
                .build();
    }


}
