package com.bo.request.controller;

import com.bo.common.util.Constants;
import com.bo.common.dto.ApiResponse;
import com.bo.common.enums.RequestStatus;
import com.bo.common.security.jwt.JwtUser;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.service.RequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(Constants.API_BASE_PATH + "/requests")
@RequiredArgsConstructor
public class ServiceRequestController {

    private final RequestService requestService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ServiceRequestDTO>>> getAllRequests(
            @RequestParam(required = false) RequestStatus status,
            @AuthenticationPrincipal JwtUser user,
            @PageableDefault(page = 0, size = 10) Pageable pageable) {
        Page<ServiceRequestDTO> requests = requestService.getAllRequests(user.username(), status, pageable);
        return ResponseEntity.ok(ApiResponse.success(requests, Constants.REQUESTS_FETCHED));
    }


    @PostMapping
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> createRequest(
            @RequestBody RequestBodyDTO requestDTO,
            @AuthenticationPrincipal JwtUser user
    ) {
        ServiceRequestDTO created = requestService.createRequest(requestDTO, user.username());
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, Constants.REQUEST_CREATED));
    }

    // a MAKER cannot edit requests; a CHECKER edits (and approves / rejects) them
    @PreAuthorize("hasRole('CHECKER')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> updateRequest(
            @PathVariable String id,
            @RequestBody RequestBodyDTO requestDTO
    ) {
        ServiceRequestDTO updated = requestService.updateRequest(id, requestDTO);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(ApiResponse.success(updated, Constants.REQUEST_UPDATED));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceRequestDTO>> getRequestById(@PathVariable String id) {
        ServiceRequestDTO request = requestService.getRequestById(id);

        return ResponseEntity.ok(ApiResponse.success(request, Constants.REQUEST_FETCHED));
    }

}
