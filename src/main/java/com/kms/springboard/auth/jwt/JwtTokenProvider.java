package com.kms.springboard.auth.jwt;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class JwtTokenProvider {

    // access/refresh가 같은 키로 서명되므로 타입 클레임으로 구분한다.
    // 구분하지 않으면 수명이 긴 refresh token을 Bearer access token으로 쓸 수 있다.
    public static final String TYPE_CLAIM = "typ";
    public static final String ACCESS = "access";
    public static final String REFRESH = "refresh";

    @Value("${jwt.secret}")
    private String jwtSecret;

    private Key key;

    @PostConstruct
    public void init() {
        byte[] secretBytes;
        try{
            secretBytes = Decoders.BASE64.decode(jwtSecret);
        }catch (IllegalArgumentException | DecodingException e){
            // jjwt는 BASE64가 아니면 DecodingException을 던진다. 잡지 않으면 기동이 실패한다
            secretBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        }
        key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String generate(String subject, Date expiredAt, String type){
        return Jwts.builder()
                .setSubject(subject)
                .claim(TYPE_CLAIM, type)
                .setIssuedAt(new Date())
                .setExpiration(expiredAt)
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();
    }

    public String getUserIdFromToken(String token) {
        return parse(token).getSubject();
    }

    /** 서명·만료가 유효하고 타입이 일치할 때만 true */
    public boolean validateToken(String token, String expectedType) {
        try{
            return expectedType.equals(parse(token).get(TYPE_CLAIM, String.class));
        }catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    private Claims parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
