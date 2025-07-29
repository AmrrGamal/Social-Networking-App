package com.amr.dto.requests;

import com.amr.CustomAnnotations.ValidEmail;
import com.amr.CustomAnnotations.ValidPassword;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginDto {
    @ValidEmail
    private String email;

    @ValidPassword
    private String password;
}
