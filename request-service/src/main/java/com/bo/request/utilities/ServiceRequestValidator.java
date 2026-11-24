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
        if (dto.getCategory() == null || dto.getCategory().isBlank()) {
            throw BadRequestException.missing("category");
        }

        // Required for all categories
        requirePositiveNumber(dto.getNid(), "nid");

        String category = dto.getCategory().trim().toUpperCase();

        switch (category) {
            case "CARD_SERVICE_INQUIRY" -> {
                requirePositiveNumber(dto.getAccountNumber(), "accountNumber");
            }
            case "ACCOUNT_SERVICE_INQUIRY" -> {
                requireNonBlank(dto.getCustomerName(), "customerName");
            }
            case "LOAN_SERVICE_INQUIRY" -> {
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
