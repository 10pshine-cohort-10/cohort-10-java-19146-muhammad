package com.mshiraz.contacts_backend.exception;

import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

/**
 * Shape of every error the API returns. {@code fieldErrors} is only set for validation failures.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
		Instant timestamp,
		int status,
		String error,
		String message,
		String path,
		Map<String, String> fieldErrors) {

	public static ApiError of(int status, String error, String message, String path) {
		return new ApiError(Instant.now(), status, error, message, path, null);
	}

	public static ApiError withFieldErrors(int status, String error, String message, String path,
			Map<String, String> fieldErrors) {
		return new ApiError(Instant.now(), status, error, message, path, fieldErrors);
	}
}
