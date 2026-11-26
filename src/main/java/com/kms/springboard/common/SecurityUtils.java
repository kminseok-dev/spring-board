package com.kms.springboard.common;


import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtils {

    private SecurityUtils() {}

    /** 로그인한 사용자 ID. 미인증이면 401(AuthenticationException) */
    public static String getCurrentUserId(){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        // 익명 사용자도 isAuthenticated()가 true라서 따로 걸러야 한다
        if(auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("인증이 필요합니다");
        }
        return auth.getName();
    }
}
