package com.bo.copilot.agent;

import java.util.List;

/** Output of the Policy Validation Agent. */
public record ValidationResult(
        boolean sufficient,
        List<String> missingInformation,
        List<String> unsupportedAssumptions,
        String reason) {

    public static ValidationResult insufficient(String reason) {
        return new ValidationResult(false, List.of(), List.of(), reason);
    }

    public List<String> missingOrEmpty() {
        return missingInformation == null ? List.of() : missingInformation;
    }
}
