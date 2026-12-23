package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String PATCH_NOT_NULL_SUFFIX = "NotNullWhenPresent";

	@ExceptionHandler(SellerProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
			SellerProfileNotFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(ProductNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleProductNotFound(
			ProductNotFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(DuplicateSellerProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
			DuplicateSellerProfileEmailException ex, HttpServletRequest request) {
		return build(HttpStatus.CONFLICT, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			InvalidRequestException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
			MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			String fieldName = mapSyntheticFieldName(fieldError.getField());
			String message = fieldError.getDefaultMessage() == null ? "invalid value" : fieldError.getDefaultMessage();
			errors.putIfAbsent(fieldName, message);
		}
		return build(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({ ConstraintViolationException.class, HandlerMethodValidationException.class })
	public ResponseEntity<ErrorResponse> handleParameterValidation(Exception ex, HttpServletRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (ex instanceof ConstraintViolationException cve) {
			for (ConstraintViolation<?> violation : cve.getConstraintViolations()) {
				String param = extractLeafName(violation.getPropertyPath().toString());
				errors.putIfAbsent(param, violation.getMessage());
			}
		} else if (ex instanceof HandlerMethodValidationException hmve) {
			for (ParameterValidationResult result : hmve.getParameterValidationResults()) {
				String param = result.getMethodParameter().getParameterName();
				if (param == null) {
					param = "parameter";
				}
				String message = result.getResolvableErrors().stream()
						.findFirst()
						.map(err -> err.getDefaultMessage() == null ? "invalid value" : err.getDefaultMessage())
						.orElse("invalid value");
				errors.putIfAbsent(param, message);
			}
		}
		return build(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(Exception ex, HttpServletRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		String message = "Malformed request";
		if (ex instanceof HttpMessageNotReadableException) {
			message = "Malformed JSON request body";
		} else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
			String param = mismatch.getName();
			message = "Invalid value for parameter: " + param;
			errors.put(param, "invalid type");
		} else if (ex instanceof MissingServletRequestParameterException missing) {
			String param = missing.getParameterName();
			message = "Missing required parameter: " + param;
			errors.put(param, "must not be missing");
		}
		return build(HttpStatus.BAD_REQUEST, message, request, errors);
	}

	@ExceptionHandler({
			HttpRequestMethodNotSupportedException.class,
			HttpMediaTypeNotSupportedException.class,
			NoResourceFoundException.class,
			ErrorResponseException.class
	})
	public ResponseEntity<ErrorResponse> handleFrameworkHttpException(Exception ex, HttpServletRequest request) {
		if (ex instanceof HttpRequestMethodNotSupportedException methodEx) {
			return build(HttpStatus.METHOD_NOT_ALLOWED, methodEx.getMessage(), request, Map.of());
		}
		if (ex instanceof HttpMediaTypeNotSupportedException mediaEx) {
			return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, mediaEx.getMessage(), request, Map.of());
		}
		if (ex instanceof NoResourceFoundException noResourceEx) {
			return build(HttpStatus.NOT_FOUND, noResourceEx.getMessage(), request, Map.of());
		}
		ErrorResponseException responseEx = (ErrorResponseException) ex;
		HttpStatusCode statusCode = responseEx.getStatusCode();
		String detail = responseEx.getBody().getDetail();
		String message = detail != null ? detail : statusCode.toString();
		return ResponseEntity.status(statusCode)
				.body(new ErrorResponse(statusCode.value(), message, request.getRequestURI(), Map.of()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request, Map.of());
	}

	private ResponseEntity<ErrorResponse> build(
			HttpStatus status, String message, HttpServletRequest request, Map<String, String> errors) {
		return ResponseEntity.status(status)
				.body(new ErrorResponse(status.value(), message, request.getRequestURI(), errors));
	}

	private String mapSyntheticFieldName(String fieldName) {
		if (fieldName != null && fieldName.endsWith(PATCH_NOT_NULL_SUFFIX)) {
			return fieldName.substring(0, fieldName.length() - PATCH_NOT_NULL_SUFFIX.length());
		}
		return fieldName == null ? "request" : fieldName;
	}

	private String extractLeafName(String propertyPath) {
		int lastDot = propertyPath.lastIndexOf('.');
		return lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
	}
}
