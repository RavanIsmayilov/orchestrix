package com.ravan.orchestrix.definition.dto;

import java.util.List;

public record DagValidationResponse(
        boolean valid,
        List<String> topologicalOrder,
        String error
) {
    public static DagValidationResponse ok(List<String> order) {
        return new DagValidationResponse(true, order, null);
    }

    public static DagValidationResponse invalid(String error) {
        return new DagValidationResponse(false, List.of(), error);
    }
}
