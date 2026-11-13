package com.eyatrooz.watch_store.common.error.exception;

import com.eyatrooz.watch_store.common.error.ErrorType;
import lombok.Getter;

// Thrown by the rate limiter when the limit is reached
@Getter
public class TooManyRequestsException extends ApiException {
	private final long waitSeconds;

	public TooManyRequestsException(long waitSeconds) {
		super(ErrorType.TOO_MANY_REQUESTS, buildMessage(waitSeconds));
		this.waitSeconds = waitSeconds;
	}

	// Wait time in whole minutes, at least 1
	private static String buildMessage(long waitSeconds) {
		long minutes = Math.max(1, (waitSeconds + 59) / 60);
		String unit = minutes == 1 ? "minute" : "minutes";
		return "Too many attempts. Please try again in " + minutes + " " + unit + ".";
	}
}
