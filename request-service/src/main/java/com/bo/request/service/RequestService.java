package com.bo.request.service;
import com.bo.common.enums.RequestStatus;
import com.bo.common.enums.AuditActionType;
import com.bo.common.security.Role;
import com.bo.common.security.jwt.JwtUser;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.RequestCreatedEvent;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.exception.RequestNotFoundException;
import com.bo.request.mapper.RequestMapper;
import com.bo.request.repo.ServiceRequestRepository;
import com.bo.request.utilities.ServiceRequestValidator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import static com.bo.request.entity.ServiceRequest.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class RequestService {
    private final ServiceRequestRepository requestRepository;
    private final CheckerAssignmentService checkerAssignmentService;
    private final ApplicationEventPublisher eventPublisher;

    public Page<ServiceRequestDTO> getAllRequests(
            String username,
            RequestStatus status,
            Pageable pageable
    ) {
        return requestRepository
                .findAllByFilters(status, username, pageable)
                .map(RequestMapper::toDTO);
    }

    public Page<ServiceRequestDTO> getCreatedBy(String username, RequestStatus status, Pageable pageable) {
        return requestRepository.findCreatedBy(status, username, pageable).map(RequestMapper::toDTO);
    }

    public Page<ServiceRequestDTO> getAssignedTo(String username, RequestStatus status, Pageable pageable) {
        return requestRepository.findAssignedTo(status, username, pageable).map(RequestMapper::toDTO);
    }

    /** True when the user created the request or it is assigned to them (used to protect its audit trail). */
    public boolean isCreatorOrAssignee(String requestId, String username) {
        return requestRepository.findById(requestId)
                .map(r -> username.equals(r.getCreatedBy()) || username.equals(r.getAssignee()))
                .orElse(false);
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

        ServiceRequest saved = requestRepository.save(entity);

        eventPublisher.publishEvent(new RequestCreatedEvent(
                saved.getId(),
                saved.getStatus(),
                saved.getUpdatedAt(),
                saved.getCreatedBy(),
                saved.getDetails(),
                AuditActionType.REQUEST_CREATED
        ));

        return RequestMapper.toDTO(saved);
    }

    @Transactional
    public ServiceRequestDTO updateRequest(String id, RequestBodyDTO requestDTO) {
        ServiceRequest entity = requestRepository.findById(id)
                .orElseThrow(() -> new RequestNotFoundException(id));

        ServiceRequestValidator.validateRequiredFields(requestDTO);
        ServiceRequestValidator.validateStatusTransition(entity.getStatus(), requestDTO.getStatus());

        entity.setCategory(requestDTO.getCategory());
        entity.setDetails(RequestMapper.toDetails(requestDTO));
        entity.setUpdatedAt(Instant.now());
        entity.setStatus(requestDTO.getStatus());

        ServiceRequest saved = requestRepository.save(entity);
        AuditActionType actionTaken = AuditActionType.fromStatusOnUpdate(saved.getStatus());
        eventPublisher.publishEvent(new RequestCreatedEvent(
                saved.getId(),
                saved.getStatus(),
                saved.getUpdatedAt(),
                saved.getCreatedBy(),
                saved.getDetails(),
                actionTaken
        ));

        return RequestMapper.toDTO(saved);
    }

    public ServiceRequestDTO getRequestById(String id, JwtUser jwtUser) {
        ServiceRequest entity = requestRepository.findById(id)
                .orElseThrow(() -> new RequestNotFoundException(id));
        if (jwtUser != null && jwtUser.role() == Role.MAKER) {
            if (!Objects.equals(entity.getCreatedBy(), jwtUser.username())) {
                throw new AccessDeniedException("You are not allowed to access this request");
            }
        }
        return RequestMapper.toDTO(entity);
    }


}
