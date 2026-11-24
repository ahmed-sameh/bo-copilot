package com.bo.request.utilities;

import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.exception.BadRequestException;

public final class ServiceRequestValidator {

    private ServiceRequestValidator() {
    }

    public static void validateRequiredFields(ServiceRequestDTO dto) {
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
}
