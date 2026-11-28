package com.bo.request.service;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.exception.RequestNotFoundException;
import com.bo.request.mapper.RequestMapper;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.utilities.ServiceRequestValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

import static com.bo.request.entity.ServiceRequest.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class RequestService {
    private final ServiceRequestRepository requestRepository;
    private final CheckerAssignmentService checkerAssignmentService;


    public Page<ServiceRequestDTO> getAllRequests(
            String username,
            RequestStatus status,
            Pageable pageable
    ) {
        return requestRepository
                .findAllByFilters(status, username, pageable)
                .map(RequestMapper::toDTO);
    }

    /**
     * Creates the request as DRAFT and hands it to the next CHECKER by round robin, which moves it
     * to PENDING_APPROVAL. With no checker available it stays DRAFT and unassigned, and
     * PendingAssignmentJob assigns it later.
     */
    @Transactional
    public ServiceRequestDTO createRequest(RequestBodyDTO requestDTO, String username) {

        ServiceRequestValidator.validateRequiredFields(requestDTO);
        Instant now = Instant.now();

        ServiceRequest entity = builder()
                .category(requestDTO.getCategory())
                .createdBy(username)
                .assignee(null)
                .details(RequestMapper.toDetails(requestDTO))
                .status(RequestStatus.DRAFT)
                .createdAt(now)
                .updatedAt(now)
                .submittedAt(null)
                .build();

        // network call first, so the round-robin lock taken by assign() is held only briefly
        List<String> checkers = checkerAssignmentService.fetchActiveCheckers();
        if (!checkerAssignmentService.assign(entity, checkers)) {
            log.info("No checker available for new request by {}, saved as unassigned DRAFT", username);
        }

        return RequestMapper.toDTO(requestRepository.save(entity));
    }

    @Transactional
    public ServiceRequestDTO updateRequest(String id, RequestBodyDTO requestDTO) {
        ServiceRequestValidator.validateRequiredFields(requestDTO);
        ServiceRequest request = requestRepository.findById(id).orElseThrow(() -> new RequestNotFoundException(id));

        request.setCategory(requestDTO.getCategory());
        request.setDetails(RequestMapper.toDetails(requestDTO));
        request.setUpdatedAt(Instant.now());
        request.setStatus(requestDTO.getStatus());

        return RequestMapper.toDTO(requestRepository.save(request));
    }

    public ServiceRequestDTO getRequestById(String id) {
        ServiceRequest entity = requestRepository.findById(id)
                .orElseThrow(() -> new RequestNotFoundException(id));
        return RequestMapper.toDTO(entity);
    }


}
