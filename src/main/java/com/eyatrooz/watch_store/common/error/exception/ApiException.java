package com.eyatrooz.watch_store.common.error.exception;

import com.eyatrooz.watch_store.common.error.ErrorType;
import lombok.Getter;

@Getter
public class ApiException extends RuntimeException {
	private final ErrorType errorType;

	public ApiException(ErrorType errorType, String message) {
		super(message);
		this.errorType = errorType;
	}
}
