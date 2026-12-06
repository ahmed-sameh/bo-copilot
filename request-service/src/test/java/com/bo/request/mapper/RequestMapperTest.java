package com.bo.request.mapper;

import com.bo.common.enums.AuditActionType;
import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.dto.ServiceRequestDTO;
import com.bo.request.entity.ServiceRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RequestMapperTest {

    @Test
    void bodyDetailsSurviveTheRoundTrip() {
        RequestBodyDTO body = RequestBodyDTO.builder().nid("29801011234567").accountNumber(42L).customerName("Test Customer").build();
        ServiceRequest entity = ServiceRequest.builder().id("r1").category(RequestCategory.ACCOUNT_SERVICE_INQUIRY)
                .status(RequestStatus.DRAFT).details(RequestMapper.toDetails(body)).build();

        ServiceRequestDTO dto = RequestMapper.toDTO(entity);

        assertThat(dto.getId()).isEqualTo("r1");
        assertThat(dto.getNid()).isEqualTo("29801011234567");
        assertThat(dto.getAccountNumber()).isEqualTo(42L);
        assertThat(dto.getCustomerName()).isEqualTo("Test Customer");
    }

    @Test
    void nullsAreHandled() {
        assertThat(RequestMapper.toDTO(null)).isNull();
        assertThat(RequestMapper.toDetails(null)).isNull();
        assertThat(RequestMapper.toDTO(ServiceRequest.builder().id("r2").build()).getNid()).isNull();
    }

    @Test
    void statusChangesMapToAuditActions() {
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.APPROVED)).isEqualTo(AuditActionType.REQUEST_APPROVED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.REJECTED)).isEqualTo(AuditActionType.REQUEST_REJECTED);
        assertThat(AuditActionType.fromStatusOnUpdate(RequestStatus.EXECUTED)).isEqualTo(AuditActionType.REQUEST_EXECUTED);
        assertThat(AuditActionType.fromStatusOnUpdate(null)).isEqualTo(AuditActionType.REQUEST_UPDATED);
    }
}
