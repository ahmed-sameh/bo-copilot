package com.bo.request.service;

import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import com.bo.request.mapper.RequestMapper;
import com.bo.request.repo.ServiceRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestService {
    private final ServiceRequestRepository requestRepository;


    public List<ServiceRequestDTO> getAllRequests(String assignee, String status) {
        List<ServiceRequest> requests = requestRepository.findAllByStatusAndAssignee(status,assignee);
        return requests
                .stream()
                .map(RequestMapper::toDTO)
                .toList();
    }
}
