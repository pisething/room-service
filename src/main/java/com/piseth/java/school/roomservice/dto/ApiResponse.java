package com.piseth.java.school.roomservice.dto;

import java.io.Serializable;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter @Builder(toBuilder = true)
@AllArgsConstructor @NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Standard API envelope (success only). For errors, use ProblemDetail (RFC 7807).")
public class ApiResponse<T> implements Serializable {

    @Builder.Default
    @Schema(description = "Indicates if the request was successful (always true for this envelope).")
    private boolean success = true;

    @Schema(description = "Human-friendly success message")
    private String message;

    @Schema(description = "HTTP status code (optional convenience; HTTP response already has it).")
    private Integer status;

    @Schema(description = "Returned data payload")
    private T data;

    @Schema(description = "Additional metadata, e.g., pagination")
    private Meta meta;

    @Schema(description = "Request path (optional)")
    private String path;

    @Builder.Default
    @Schema(description = "Response timestamp in UTC")
    private Instant timestamp = Instant.now();

    @Schema(description = "Trace or correlation ID")
    private String traceId;

    /* ---------- Convenience factories ---------- */

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse
        		.<T>builder()
        		.data(data)
        		.status(200)
        		.build();
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return ApiResponse
        		.<T>builder()
        		.data(data)
        		.message(message)
        		.status(200)
        		.build();
    }

    public static <T> ApiResponse<T> created(T data) {
        return ApiResponse
        		.<T>builder()
        		.data(data)
        		.status(201)
        		.build();
    }

    /* ---------- Optional pagination meta ---------- */
    @Getter @Setter @AllArgsConstructor @NoArgsConstructor @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Meta implements Serializable {
        private Integer page;          // 0-based
        private Integer size;          // page size
        private Long totalElements;    // total items
        private Integer totalPages;    // total pages
        private Boolean hasNext;       // convenience
        private Boolean hasPrevious;   // convenience
    }
}
