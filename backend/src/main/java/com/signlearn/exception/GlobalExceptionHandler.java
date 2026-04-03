package com.signlearn.exception;

import com.google.api.gax.rpc.NotFoundException;
import com.signlearn.common.ApiResponse;
import com.signlearn.dto.APIResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.http.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import javax.naming.ServiceUnavailableException;
import java.util.HashMap;
import java.util.Map;

/**
 * GlobalExceptionHandler — bắt mọi exception và trả về JSON chuẩn.
 *
 * Thay vì để Spring trả về HTML error page, tất cả exception
 * đều được chuyển thành ApiResponse<T> với HTTP status phù hợp.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ─── 400 Bad Request ──────────────────────────────────────────────────────

    /** Lỗi validation từ @Valid annotations */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<APIResponse<Map<String, String>>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field   = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            errors.put(field, message);
        });

        return ResponseEntity.badRequest()
                .body(APIResponse.<Map<String, String>>builder()
                        .success(false)
                        .message("Dữ liệu không hợp lệ")
                        .data(errors)
                        .build());
    }

    /** BadRequestException — lỗi logic nghiệp vụ */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<APIResponse<Void>> handleBadRequest(BadRequestException ex) {
        return ResponseEntity.badRequest()
                .body(APIResponse.error(ex.getMessage()));
    }

    // ─── 401 Unauthorized ────────────────────────────────────────────────────

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<APIResponse<Void>> handleUnauthorized(UnauthorizedException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(APIResponse.error(ex.getMessage()));
    }

    // ─── 404 Not Found ───────────────────────────────────────────────────────

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<APIResponse<Void>> handleNotFound(NotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(APIResponse.error(ex.getMessage()));
    }

    // ─── 409 Conflict ────────────────────────────────────────────────────────

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<APIResponse<Void>> handleConflict(ConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(APIResponse.error(ex.getMessage()));
    }

    // ─── 503 Service Unavailable ─────────────────────────────────────────────

    /** AI service (HuggingFace) đang cold start hoặc không khả dụng */
    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<APIResponse<Void>> handleServiceUnavailable(
            ServiceUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(APIResponse.error(ex.getMessage()));
    }

    // ─── File Upload Too Large ────────────────────────────────────────────────

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<APIResponse<Void>> handleFileTooLarge(
            MaxUploadSizeExceededException ex) {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(APIResponse.error("File quá lớn. Tối đa 50MB."));
    }

    // ─── 500 Internal Server Error ───────────────────────────────────────────

    /** Bắt tất cả exception không được handle cụ thể */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<APIResponse<Void>> handleGeneral(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(APIResponse.error("Đã xảy ra lỗi, vui lòng thử lại sau"));
    }
}