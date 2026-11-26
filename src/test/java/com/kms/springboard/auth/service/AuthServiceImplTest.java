package com.kms.springboard.auth.service;

import com.kms.springboard.auth.dto.LoginDto;
import com.kms.springboard.auth.jwt.JwtTokenGenerator;
import com.kms.springboard.auth.jwt.JwtTokenProvider;
import com.kms.springboard.common.Normalizer;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

    JwtTokenProvider provider;
    TokenService tokenService;
    MemberRepository memberRepository;
    PasswordEncoder passwordEncoder;
    AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret", "test-secret-key-that-is-long-enough-for-hs512-signing-0123456789abcdef");
        provider.init();
        tokenService = mock(TokenService.class);
        memberRepository = mock(MemberRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        authService = new AuthServiceImpl(memberRepository, passwordEncoder,
                mock(JwtTokenGenerator.class), provider, tokenService, new Normalizer());
    }

    @Test
    void 로그아웃하면_access_token을_블랙리스트에_올리고_refresh_token을_지운다() {
        String access = provider.generate("alice", new Date(System.currentTimeMillis() + 60_000), JwtTokenProvider.ACCESS);

        authService.logout("Bearer " + access, null);

        verify(tokenService).addToBlacklist(access);
        verify(tokenService).deleteRefreshToken("alice");
    }

    @Test
    void Authorization_헤더가_없어도_예외_없이_refresh_token으로_로그아웃한다() {
        String refresh = provider.generate("alice", new Date(System.currentTimeMillis() + 60_000), JwtTokenProvider.REFRESH);

        assertThatCode(() -> authService.logout(null, refresh)).doesNotThrowAnyException();

        verify(tokenService, never()).addToBlacklist(anyString());
        verify(tokenService).deleteRefreshToken("alice");
    }

    @Test
    void 없는_아이디와_틀린_비밀번호는_같은_메시지로_실패한다() {
        when(memberRepository.findByUserId("nobody")).thenReturn(Optional.empty());
        MemberEntity alice = MemberEntity.builder().userId("alice").password("hash").build();
        when(memberRepository.findByUserId("alice")).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches(any(), any())).thenReturn(false);

        String unknownUser = messageOf(login("nobody"));
        String wrongPassword = messageOf(login("alice"));

        assertThat(unknownUser).isEqualTo(wrongPassword);
    }

    private LoginDto login(String userId) {
        LoginDto dto = new LoginDto();
        dto.setUserId(userId);
        dto.setPassword("password1");
        return dto;
    }

    private String messageOf(LoginDto dto) {
        try {
            authService.login(dto);
            throw new AssertionError("로그인이 실패해야 한다");
        } catch (BadCredentialsException e) {
            return e.getMessage();
        }
    }
}
