package com.bo.request.utilities;

import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.exception.BadRequestException;

public final class ServiceRequestValidator {

    private ServiceRequestValidator() {
    }

    public static void validateRequiredFields(RequestBodyDTO dto) {
        if (dto == null) {
            throw BadRequestException.invalid("body", "NULL_BODY", "Request body must not be null");
        }
        if (dto.getCategory() == null) {
            throw BadRequestException.missing("category");
        }

        requireNonBlank(dto.getNid(), "nid");
        if (!dto.getNid().trim().matches("\\d{14}")) {
            throw BadRequestException.invalid("nid", "INVALID_FORMAT", "nid must be exactly 14 digits");
        }

        switch (dto.getCategory()) {
            case CARD_SERVICE_INQUIRY -> {
                requirePositiveNumber(dto.getAccountNumber(), "accountNumber");
            }
            case ACCOUNT_SERVICE_INQUIRY -> {
                requireNonBlank(dto.getCustomerName(), "customerName");
            }
            case LOAN_SERVICE_INQUIRY -> {
                requirePositiveNumber(dto.getAccountNumber(), "accountNumber");
                requirePositiveNumber(dto.getCommercialRegisterNumber(), "commercialRegisterNumber");
            }
            default -> throw BadRequestException.invalid(
                    "category", "UNSUPPORTED_VALUE", "Unsupported category: " + dto.getCategory());
        }
    }

    private static void requirePositiveNumber(Number value, String field) {
        if (value == null) {
            throw BadRequestException.missing(field);
        }
        if (value.longValue() <= 0) {
            throw BadRequestException.invalid(field, "NON_POSITIVE", field + " must be greater than 0");
        }
    }

    private static void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw BadRequestException.missing(field);
        }
    }

    public static void validateStatusTransition(RequestStatus currentStatus, RequestStatus targetStatus) {
        if (currentStatus == null) {
            throw BadRequestException.invalid("status", "MISSING_CURRENT_STATUS", "Current request status must not be null");
        }

        // If no target status is supplied on an update, keep the existing status.
        if (targetStatus == null || currentStatus == targetStatus) {
            return;
        }

        if (currentStatus == RequestStatus.EXECUTED) {
            throw BadRequestException.invalid(
                    "status", "ALREADY_EXECUTED", "Executed requests cannot be modified or transitioned");
        }

        if (targetStatus == RequestStatus.EXECUTED) {
            throw BadRequestException.invalid(
                    "status", "MANUAL_EXECUTE_FORBIDDEN", "Status cannot be set to EXECUTED via update");
        }


        if (targetStatus == RequestStatus.DRAFT) {
            throw BadRequestException.invalid(
                    "status", "INVALID_DRAFT_TRANSITION", "Requests cannot be returned to DRAFT status");
        }

        boolean allowed = switch (currentStatus) {
            case DRAFT -> targetStatus == RequestStatus.PENDING_APPROVAL;
            case PENDING_APPROVAL -> targetStatus == RequestStatus.APPROVED || targetStatus == RequestStatus.REJECTED;
            case APPROVED -> targetStatus == RequestStatus.EXECUTED;
            case REJECTED, EXECUTED -> false;
        };

        if (!allowed) {
            throw BadRequestException.invalid(
                    "status",
                    "INVALID_STATUS_TRANSITION",
                    "Cannot transition request status from " + currentStatus + " to " + targetStatus);
        }
    }

}
