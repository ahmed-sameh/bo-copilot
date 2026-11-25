package com.bo.request.dto;

import com.bo.common.enums.RequestCategory;
import com.bo.common.enums.RequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequestBodyDTO {

    private RequestCategory category;

    private String assignee;

    private RequestStatus status;

    private String nid;

    private Long accountNumber;

    private String customerName;

    private Long commercialRegisterNumber;

}
