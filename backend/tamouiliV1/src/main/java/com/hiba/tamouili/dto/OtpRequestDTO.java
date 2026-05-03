package com.hiba.tamouili.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OtpRequestDTO {
    
    private String email;
    
    private String code;
}
