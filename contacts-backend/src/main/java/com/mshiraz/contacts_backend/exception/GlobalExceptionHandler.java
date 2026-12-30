package com.mshiraz.contacts_backend.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));

		return buildValidationError(fieldErrors, request);
	}

	/** Same thing for query params, for example /api/contacts?size=0. */
	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ApiError> handleParamValidation(HandlerMethodValidationException ex,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		ex.getParameterValidationResults().forEach(result -> fieldErrors.putIfAbsent(
				result.getMethodParameter().getParameterName(),
				result.getResolvableErrors().getFirst().getDefaultMessage()));

		return buildValidationError(fieldErrors, request);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		log.warn("Unreadable request body on {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, "Malformed or missing request body", request);
	}

	/** For example /api/contacts/abc, where the id has to be a number. */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
			HttpServletRequest request) {
		log.warn("Invalid value for '{}' on {}", ex.getName(), request.getRequestURI());
		return build(HttpStatus.BAD_REQUEST, "Invalid value for '" + ex.getName() + "'", request);
	}

	@ExceptionHandler(BadRequestException.class)
	public ResponseEntity<ApiError> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
		log.warn("Bad request on {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		log.warn("Resource not found on {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
	}

	@ExceptionHandler(DuplicateResourceException.class)
	public ResponseEntity<ApiError> handleDuplicate(DuplicateResourceException ex, HttpServletRequest request) {
		log.warn("Duplicate resource on {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.CONFLICT, ex.getMessage(), request);
	}

	/** Wrong login details, or a protected endpoint called without a valid token. */
	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
		log.warn("Unauthorized on {}: {}", request.getRequestURI(), ex.getMessage());
		String message = ex instanceof BadCredentialsException
				? ex.getMessage()
				: "You need to log in to access this resource";
		return build(HttpStatus.UNAUTHORIZED, message, request);
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> handleUploadTooLarge(MaxUploadSizeExceededException ex,
			HttpServletRequest request) {
		log.warn("Upload too large on {}", request.getRequestURI());
		return build(HttpStatus.CONTENT_TOO_LARGE, "The file is too large, 2 MB is the limit", request);
	}

	/** The request has no file in it, or the upload was cut off. */
	@ExceptionHandler(MultipartException.class)
	public ResponseEntity<ApiError> handleBadUpload(MultipartException ex, HttpServletRequest request) {
		log.warn("Bad upload on {}: {}", request.getRequestURI(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, "The file could not be uploaded", request);
	}

	/** Covers Spring's own web errors: unknown URL (404), wrong HTTP method (405), unsupported media type (415)... */
	@ExceptionHandler({ ErrorResponseException.class, ServletException.class })
	public ResponseEntity<ApiError> handleSpringWebError(Exception ex, HttpServletRequest request) {
		HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
		String message = "Request could not be processed";
		if (ex instanceof org.springframework.web.ErrorResponse errorResponse) {
			status = HttpStatus.valueOf(errorResponse.getStatusCode().value());
			message = errorResponse.getBody().getDetail();
		}
		log.warn("{} on {}", status, request.getRequestURI());
		return build(status, message, request);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unexpected error on {}", request.getRequestURI(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again later.", request);
	}

	private ResponseEntity<ApiError> buildValidationError(Map<String, String> fieldErrors,
			HttpServletRequest request) {
		log.warn("Validation failed on {}: {}", request.getRequestURI(), fieldErrors);
		HttpStatus status = HttpStatus.BAD_REQUEST;
		return ResponseEntity.status(status).body(ApiError.withFieldErrors(
				status.value(), status.getReasonPhrase(), "Validation failed", request.getRequestURI(), fieldErrors));
	}

	private ResponseEntity<ApiError> build(HttpStatus status, String message, HttpServletRequest request) {
		return ResponseEntity.status(status).body(
				ApiError.of(status.value(), status.getReasonPhrase(), message, request.getRequestURI()));
	}
}
