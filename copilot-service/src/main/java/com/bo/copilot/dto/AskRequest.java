package com.bo.copilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * @param question       what the employee typed
 * @param prepareRequest true = also let the Request Preparation Agent build a service-request draft
 * @param history        the last messages of the chat (optional). The backend keeps no memory, the frontend sends it.
 */
public record AskRequest(@NotBlank @Size(max = 2000) String question, boolean prepareRequest,
                         @Size(max = 20) List<ChatTurn> history) {
}
