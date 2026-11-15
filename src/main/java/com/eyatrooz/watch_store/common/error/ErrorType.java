package com.eyatrooz.watch_store.common.error;

import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;

import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorType {

	VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
	INVALID_FILE(HttpStatus.BAD_REQUEST),
	INCORRECT_PASSWORD(HttpStatus.BAD_REQUEST),
	INVALID_CODE(HttpStatus.BAD_REQUEST),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
	UNAUTHENTICATED(HttpStatus.UNAUTHORIZED),
	FORBIDDEN(HttpStatus.FORBIDDEN),
	NOT_FOUND(HttpStatus.NOT_FOUND),
	DUPLICATE_ACCOUNT(HttpStatus.CONFLICT),
	PROFILE_ALREADY_EXISTS(HttpStatus.CONFLICT),
	PROFILE_REQUIRED(HttpStatus.CONFLICT),
	EMPTY_CART(HttpStatus.CONFLICT),
	OUT_OF_STOCK(HttpStatus.CONFLICT),
	CANCEL_WINDOW_CLOSED(HttpStatus.CONFLICT),
	INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT),
	ORDER_IN_PROGRESS(HttpStatus.CONFLICT),
	TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR);

    private final HttpStatus status;

}
