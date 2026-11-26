package com.kms.springboard.member.controller;

import com.kms.springboard.common.Normalizer;
import com.kms.springboard.common.SecurityUtils;
import com.kms.springboard.common.dto.ApiResponse;
import com.kms.springboard.member.dto.MemberDto;
import com.kms.springboard.member.dto.MemberResponseDto;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.service.MemberService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class MemberController {
    private final MemberService memberService;
    private final Normalizer normalizer;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<Void>> register(@Valid @RequestBody MemberDto memberDto){
        memberService.saveDto(memberDto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("회원가입이 완료되었습니다",null));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<MemberResponseDto>> getMember(@PathVariable String userId) {
        String normalizedUserId = normalizer.normalize(userId);
        MemberEntity member = memberService.findByUserId(normalizedUserId)
                .orElseThrow(() -> new EntityNotFoundException("회원을 찾을 수 없습니다"));

        boolean self = normalizedUserId.equals(SecurityUtils.getCurrentUserId());
        MemberResponseDto res = MemberResponseDto.builder()
                .userId(member.getUserId())
                .username(member.getUsername())
                .email(self ? member.getEmail() : null)
                .build();
        return ResponseEntity.ok(ApiResponse.success("회원 조회 성공", res));
    }
}
