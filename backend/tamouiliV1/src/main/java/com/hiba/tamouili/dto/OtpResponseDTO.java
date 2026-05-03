package com.hiba.tamouili.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtpResponseDTO {
    
    private boolean success;
    
    private String message;
    
    @Builder.Default
    private Boolean otpValide = false;
}
