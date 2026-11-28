package com.bo.common.enums;

public enum AuditActionType {
    REQUEST_CREATED,
    REQUEST_UPDATED,
    REQUEST_SUBMITTED,
    REQUEST_APPROVED,
    REQUEST_REJECTED,
    REQUEST_EXECUTED;

    public static AuditActionType fromStatusOnUpdate(RequestStatus status) {
        if (status == null) {
            return REQUEST_UPDATED;
        }
        return switch (status) {
            case DRAFT -> REQUEST_CREATED;
            case PENDING_APPROVAL -> REQUEST_UPDATED;
            case APPROVED -> REQUEST_APPROVED;
            case REJECTED -> REQUEST_REJECTED;
            case EXECUTED -> REQUEST_EXECUTED;
        };
    }
}