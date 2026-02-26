package com.kms.springboard.auth.service;

import com.kms.springboard.auth.dto.JwtTokenResponse;
import com.kms.springboard.auth.dto.LoginDto;
import com.kms.springboard.auth.jwt.JwtTokenGenerator;
import com.kms.springboard.auth.jwt.JwtTokenProvider;
import com.kms.springboard.common.Normalizer;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import jakarta.persistence.EntityNotFoundException;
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
@Transactional
public class AuthServiceImpl implements AuthService {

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
                .orElseThrow(() -> new EntityNotFoundException("사용자를 찾을 수 없습니다"));

        if(!passwordEncoder.matches(loginDto.getPassword(), member.getPassword())) {
            throw new BadCredentialsException(" 비밀번호가 일치하지 않습니다");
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
        if(!jwtTokenProvider.validateToken(refreshToken)) {
            throw new BadCredentialsException("유효하지 않은 refresh token입니다");
        }

        String userId = jwtTokenProvider.getUserIdFromToken(refreshToken);

        if(!tokenService.validateRefreshToken(userId, refreshToken)) {
            throw new BadCredentialsException("저장된 refresh token과 일치하지 않습니다");
        }

        JwtTokenResponse newTokenResponse = jwtTokenGenerator.generateToken(userId);

        tokenService.deleteRefreshToken(userId);
        tokenService.saveRefreshToken(userId, newTokenResponse.getRefreshToken());

        log.info("토큰 리프레시 완료: {}", userId);

        return newTokenResponse;
    }


    @Override
    public void logout(String authHeader, String refreshToken) {
        String userId = extractUserIdFromAccessToken(authHeader);
        blacklistAccessToken(authHeader, refreshToken);
        deleteRefreshToken(userId, refreshToken);

        log.info("로그아웃: {}", userId);
    }

    private String extractUserIdFromAccessToken(String authHeader) {
        if(!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            return null;
        }
        try{
            String accessToken = authHeader.substring(7);
            return jwtTokenProvider.getUserIdFromToken(accessToken);
        } catch (Exception e) {
            log.error("userId 추출 실패");
            return null;
        }
    }

    private void blacklistAccessToken(String authHeader, String userId) {
        if(StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            return;
        }
        try{
            String accessToken = authHeader.substring(7);
            if(jwtTokenProvider.validateToken(accessToken)) {
                tokenService.addToBlacklist(accessToken);
                log.info("accessToken 블랙리스트 등록: {}", userId);
            }
        } catch (Exception e) {
            log.error("블랙리스트 등록 실패");
        }
    }

    private void deleteRefreshToken(String userId, String refreshToken) {
        if(userId == null && !StringUtils.hasText(refreshToken)) {
            return;
        }
        try{
            String targetUserId = userId;
            if(targetUserId == null) {
                targetUserId = jwtTokenProvider.getUserIdFromToken(refreshToken);
            }
            tokenService.deleteRefreshToken(targetUserId);
            log.info("RefreshToken 삭제");
        } catch (Exception e) {
            log.error("RefreshToken 삭제 실패");
        }
    }
}
