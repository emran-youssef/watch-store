package com.eyatrooz.watch_store.common.error.response;

import com.eyatrooz.watch_store.common.error.ErrorType;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
		String type,
		String message,
		List<FieldErrorItem> fieldErrors,
		String path,
		Instant timestamp) {

	public record FieldErrorItem(String field, String message) {
	}

    public static ErrorResponse build(ErrorType type, String message, List<FieldErrorItem> fieldErrors, String path){
        return new ErrorResponse(type.name(), message, fieldErrors, path, Instant.now());
    }
}
