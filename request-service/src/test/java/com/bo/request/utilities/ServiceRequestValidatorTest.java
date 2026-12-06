package com.bo.request.utilities;

import com.bo.common.enums.RequestCategory;
import com.bo.request.dto.RequestBodyDTO;
import com.bo.request.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Per-category validation rules for service requests. */
class ServiceRequestValidatorTest {

    private static final String NID = "29801011234567";

    private RequestBodyDTO.RequestBodyDTOBuilder card() {
        return RequestBodyDTO.builder().category(RequestCategory.CARD_SERVICE_INQUIRY).nid(NID).accountNumber(1002003004L);
    }

    @Test
    void validCardRequestPasses() {
        assertThatCode(() -> ServiceRequestValidator.validateRequiredFields(card().build())).doesNotThrowAnyException();
    }

    @Test
    void nullBodyIsRejected() {
        assertThatThrownBy(() -> ServiceRequestValidator.validateRequiredFields(null))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void missingCategoryIsRejected() {
        BadRequestException ex = (BadRequestException) catchThrowable(card().category(null).build());
        assertThat(ex.getField()).isEqualTo("category");
    }

    @Test
    void nationalIdMustBe14Digits() {
        BadRequestException ex = (BadRequestException) catchThrowable(card().nid("12345").build());
        assertThat(ex.getField()).isEqualTo("nid");
        ex = (BadRequestException) catchThrowable(card().nid("2980101123456A").build());
        assertThat(ex.getField()).isEqualTo("nid");
    }

    @Test
    void cardRequestNeedsPositiveAccountNumber() {
        assertThat(((BadRequestException) catchThrowable(card().accountNumber(null).build())).getField())
                .isEqualTo("accountNumber");
        assertThat(((BadRequestException) catchThrowable(card().accountNumber(-5L).build())).getField())
                .isEqualTo("accountNumber");
    }

    @Test
    void accountRequestNeedsCustomerName() {
        RequestBodyDTO dto = RequestBodyDTO.builder().category(RequestCategory.ACCOUNT_SERVICE_INQUIRY).nid(NID).customerName(" ").build();
        assertThat(((BadRequestException) catchThrowable(dto)).getField()).isEqualTo("customerName");
    }

    @Test
    void loanRequestNeedsCommercialRegisterNumber() {
        RequestBodyDTO dto = RequestBodyDTO.builder().category(RequestCategory.LOAN_SERVICE_INQUIRY)
                .nid(NID).accountNumber(100L).build();
        assertThat(((BadRequestException) catchThrowable(dto)).getField()).isEqualTo("commercialRegisterNumber");
    }

    @Test
    void completeLoanRequestPasses() {
        RequestBodyDTO dto = RequestBodyDTO.builder().category(RequestCategory.LOAN_SERVICE_INQUIRY)
                .nid(NID).accountNumber(100L).commercialRegisterNumber(555L).build();
        assertThatCode(() -> ServiceRequestValidator.validateRequiredFields(dto)).doesNotThrowAnyException();
    }

    private static Throwable catchThrowable(RequestBodyDTO dto) {
        try {
            ServiceRequestValidator.validateRequiredFields(dto);
        } catch (BadRequestException e) {
            return e;
        }
        throw new AssertionError("expected BadRequestException");
    }
}
