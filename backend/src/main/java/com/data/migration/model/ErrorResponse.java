package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ErrorResponse {

    private String errorCode;

    private String errorMessage;

    private LocalDateTime timestamp;
}