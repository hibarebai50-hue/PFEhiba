package com.hiba.tamouili.dto;

import lombok.*;

/**
 * Simple response DTO for API operations
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponseDTO {
    private Boolean success;
    private String message;
    private Object data;
}
