package com.bo.copilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * @param question       what the employee typed
 * @param prepareRequest true = also let the Request Preparation Agent build a service-request draft
 */
public record AskRequest(@NotBlank @Size(max = 2000) String question, boolean prepareRequest) {
}
