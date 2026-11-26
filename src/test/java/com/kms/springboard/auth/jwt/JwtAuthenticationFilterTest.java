package com.kms.springboard.auth.jwt;

import com.kms.springboard.auth.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    static final String SECRET = "test-secret-key-that-is-long-enough-for-hs512-signing-0123456789abcdef";

    JwtTokenProvider provider;
    TokenService tokenService;
    JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret", SECRET);
        provider.init();
        tokenService = mock(TokenService.class);
        filter = new JwtAuthenticationFilter(provider, tokenService);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 유효한_access_token이면_인증된다() throws Exception {
        String token = token("alice", JwtTokenProvider.ACCESS);

        run(token);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("alice");
    }

    @Test
    void 로그아웃으로_블랙리스트에_오른_토큰은_인증되지_않는다() throws Exception {
        String token = token("alice", JwtTokenProvider.ACCESS);
        when(tokenService.isBlacklisted(token)).thenReturn(true);

        run(token);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void refresh_token을_Bearer로_보내면_인증되지_않는다() throws Exception {
        when(tokenService.isBlacklisted(anyString())).thenReturn(false);

        run(token("alice", JwtTokenProvider.REFRESH));

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private String token(String userId, String type) {
        return provider.generate(userId, new Date(System.currentTimeMillis() + 60_000), type);
    }

    private void run(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
    }
}
