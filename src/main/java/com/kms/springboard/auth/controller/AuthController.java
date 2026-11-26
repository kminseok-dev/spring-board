package com.kms.springboard.auth.controller;


import com.kms.springboard.auth.dto.JwtTokenResponse;
import com.kms.springboard.auth.dto.LoginDto;
import com.kms.springboard.auth.service.AuthService;
import com.kms.springboard.common.dto.ApiResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "REFRESH_TOKEN";
    private static final int REFRESH_COOKIE_MAX_AGE = 7 * 24 * 60 * 60;

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<JwtTokenResponse>> login(
            @Valid @RequestBody LoginDto loginDto,
            HttpServletResponse response){
        log.info("Login attempt for user: {}", loginDto.getUserId());

        JwtTokenResponse tokenResponse = authService.login(loginDto);
        setRefreshTokenCookie(response, tokenResponse.getRefreshToken(), REFRESH_COOKIE_MAX_AGE);

        return ResponseEntity.ok(ApiResponse.success("로그인 성공", withoutRefreshToken(tokenResponse)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response){
        // 토큰 값은 로그에 남기지 않는다
        authService.logout(authHeader, refreshToken);
        setRefreshTokenCookie(response, null, 0);

        return ResponseEntity.ok(ApiResponse.success("로그아웃되었습니다", null));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<JwtTokenResponse>> refresh(
            @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletResponse response){
        JwtTokenResponse tokenResponse = authService.refreshToken(refreshToken);
        setRefreshTokenCookie(response, tokenResponse.getRefreshToken(), REFRESH_COOKIE_MAX_AGE);

        return ResponseEntity.ok(ApiResponse.success("토큰 재발급 완료", withoutRefreshToken(tokenResponse)));
    }

    // refresh token은 HttpOnly 쿠키로만 전달한다. body에도 담으면 JS에서 읽을 수 있어 HttpOnly의 의미가 없다
    private JwtTokenResponse withoutRefreshToken(JwtTokenResponse token) {
        return JwtTokenResponse.of(token.getAccessToken(), null, token.getExpiredIn(), token.getGrantType());
    }

    private void setRefreshTokenCookie(HttpServletResponse response, String refreshToken, int maxAge) {
        Cookie cookie = new Cookie(REFRESH_COOKIE, refreshToken);
        cookie.setPath("/api/auth");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setMaxAge(maxAge);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }
}
