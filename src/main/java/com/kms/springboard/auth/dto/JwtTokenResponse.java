package com.kms.springboard.auth.dto;


import lombok.AllArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JwtTokenResponse {
    private String accessToken;
    private String refreshToken;
    private Long expiredIn;
    private String grantType;

    public static JwtTokenResponse of(String accessToken, String refreshToken, Long expiredIn, String grantType) {
        return new JwtTokenResponse(accessToken, refreshToken, expiredIn, grantType);
    }

}
