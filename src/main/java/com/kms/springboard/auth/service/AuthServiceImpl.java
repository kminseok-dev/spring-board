package com.kms.springboard.auth.service;

import com.kms.springboard.auth.dto.JwtTokenResponse;
import com.kms.springboard.auth.dto.LoginDto;
import com.kms.springboard.auth.jwt.JwtTokenGenerator;
import com.kms.springboard.auth.jwt.JwtTokenProvider;
import com.kms.springboard.common.Normalizer;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    // 아이디가 없는 경우와 비밀번호가 틀린 경우를 같은 응답으로 돌려 아이디 존재 여부를 노출하지 않는다
    private static final String LOGIN_FAILED = "아이디 또는 비밀번호가 일치하지 않습니다";

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenGenerator jwtTokenGenerator;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenService tokenService;
    private final Normalizer normalizer;


    @Override
    public JwtTokenResponse login(LoginDto loginDto) {
        String normalizedUserId = normalizer.normalize(loginDto.getUserId());

        MemberEntity member = memberRepository.findByUserId(normalizedUserId)
                .orElseThrow(() -> new BadCredentialsException(LOGIN_FAILED));

        if(!passwordEncoder.matches(loginDto.getPassword(), member.getPassword())) {
            throw new BadCredentialsException(LOGIN_FAILED);
        }
        JwtTokenResponse tokenResponse = jwtTokenGenerator.generateToken(normalizedUserId);

        tokenService.saveRefreshToken(normalizedUserId, tokenResponse.getRefreshToken());

        log.info("사용자 로그인 성공: {}", normalizedUserId);
        return tokenResponse;
    }

    @Override
    public JwtTokenResponse refreshToken(String refreshToken) {
        if(!StringUtils.hasText(refreshToken)) {
            throw new BadCredentialsException("Refresh token이 필요합니다");
        }
        if(!jwtTokenProvider.validateToken(refreshToken, JwtTokenProvider.REFRESH)) {
            throw new BadCredentialsException("유효하지 않은 refresh token입니다");
        }

        String userId = jwtTokenProvider.getUserIdFromToken(refreshToken);

        if(!tokenService.validateRefreshToken(userId, refreshToken)) {
            throw new BadCredentialsException("저장된 refresh token과 일치하지 않습니다");
        }

        JwtTokenResponse newTokenResponse = jwtTokenGenerator.generateToken(userId);
        // set은 기존 값을 덮어쓰므로 delete 후 save가 필요 없다
        tokenService.saveRefreshToken(userId, newTokenResponse.getRefreshToken());

        log.info("토큰 리프레시 완료: {}", userId);

        return newTokenResponse;
    }


    @Override
    public void logout(String authHeader, String refreshToken) {
        String accessToken = bearerToken(authHeader);
        String userId = null;

        if(accessToken != null && jwtTokenProvider.validateToken(accessToken, JwtTokenProvider.ACCESS)) {
            userId = jwtTokenProvider.getUserIdFromToken(accessToken);
            // 만료 전까지 이 access token으로 다시 인증하지 못하게 막는다
            tokenService.addToBlacklist(accessToken);
        } else if(StringUtils.hasText(refreshToken)
                && jwtTokenProvider.validateToken(refreshToken, JwtTokenProvider.REFRESH)) {
            // access token이 이미 만료됐어도 refresh token으로 사용자를 찾아 세션을 끝낸다
            userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        }

        if(userId != null) {
            tokenService.deleteRefreshToken(userId);
        }
        log.info("로그아웃: {}", userId);
    }

    private String bearerToken(String authHeader) {
        if(StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
}
