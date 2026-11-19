package com.bo.request.controller;

import com.bo.common.util.Constants;
import com.bo.common.dto.ApiResponse;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.service.RequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(Constants.API_BASE_PATH + "/requests")
@RequiredArgsConstructor
public class ServiceRequestController {

    private final RequestService requestService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceRequestDTO>>> getAllRequests(
            @RequestParam(required = false) String assignee,
            @RequestParam(required = false) String status
    ) {
        List<ServiceRequestDTO> requests = requestService.getAllRequests(assignee, status);

        return ResponseEntity.ok(ApiResponse.success(requests, Constants.REQUESTS_FETCHED));
    }
}
