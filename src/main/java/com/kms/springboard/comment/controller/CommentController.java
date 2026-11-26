package com.kms.springboard.comment.controller;

import com.kms.springboard.comment.dto.CommentDto;
import com.kms.springboard.comment.service.CommentService;
import com.kms.springboard.common.SecurityUtils;
import com.kms.springboard.common.dto.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/api/boards/{boardId}")
public class CommentController {
    private final CommentService commentService;

    @PostMapping("/comments")
    public ResponseEntity<ApiResponse<CommentDto>> createComment(
            @PathVariable Long boardId,
            @Valid @RequestBody CommentDto request) {
        CommentDto savedComment = commentService.createComment(boardId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("댓글 작성 완료", savedComment));
    }

    // GET /api/boards/** 는 공개 경로지만 댓글 목록은 로그인 사용자만 본다
    @GetMapping("/comments")
    public ResponseEntity<ApiResponse<Page<CommentDto>>> getCommentsByBoardId(
            @PathVariable Long boardId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "10") @Positive @Max(100) int size) {
        SecurityUtils.getCurrentUserId();
        Page<CommentDto> comments = commentService.findByBoardId(boardId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("해당 게시글 댓글 조회 성공", comments));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<Page<CommentDto>>> getCommentsByUserId(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "10") @Positive @Max(100) int size) {
        if(!SecurityUtils.getCurrentUserId().equals(userId)){
            throw new AccessDeniedException("해당 사용자만 조회할 수 있습니다");
        }
        Page<CommentDto> comments = commentService.findByUserId(userId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("해당 유저가 작성한 댓글 조회 성공", comments));
    }

    @PutMapping("/{commentId}")
    public ResponseEntity<ApiResponse<CommentDto>> updateComment(
            @PathVariable Long commentId,
            @Valid @RequestBody CommentDto commentDto) {
        CommentDto updated = commentService.updateComment(commentId, commentDto);
        return ResponseEntity.ok(ApiResponse.success("댓글 수정 완료", updated));
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(@PathVariable Long commentId) {
        commentService.deleteComment(commentId);
        return ResponseEntity.ok(ApiResponse.success("댓글 삭제 완료", null));
    }
}
