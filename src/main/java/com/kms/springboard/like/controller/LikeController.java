package com.kms.springboard.like.controller;


import com.kms.springboard.common.SecurityUtils;
import com.kms.springboard.common.dto.ApiResponse;
import com.kms.springboard.like.dto.LikeDto;
import com.kms.springboard.like.service.LikeService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Validated
public class LikeController {

    private final LikeService likeService;

    @PostMapping("/api/boards/{boardId}/like")
    public ResponseEntity<ApiResponse<Void>> like(@PathVariable Long boardId){
        boolean liked = likeService.toggleLike(boardId, SecurityUtils.getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.success(liked ? "좋아요를 눌렀습니다." : "좋아요를 취소했습니다.", null));
    }

    @GetMapping("/api/boards/{boardId}/like/count")
    public ResponseEntity<ApiResponse<Long>> getLikeCount(@PathVariable Long boardId){
        return ResponseEntity.ok(ApiResponse.success("좋아요 개수 조회", likeService.getLikeCount(boardId)));
    }

    // 기존 /api/boards/like/{boardId} 와 /api/boards/like/{userId} 는 같은 경로라 요청 시 어느 쪽인지 정할 수 없었다
    @GetMapping("/api/boards/{boardId}/likes")
    public ResponseEntity<ApiResponse<Page<LikeDto>>> getLikeUsers(
            @PathVariable Long boardId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Positive @Max(100) int size){
        Page<LikeDto> users = likeService.getLikeUsers(boardId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("좋아요 누른 사람 목록 조회", users));
    }

    @GetMapping("/api/users/{userId}/likes")
    public ResponseEntity<ApiResponse<Page<LikeDto>>> getLikeBoards(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "20") @Positive @Max(100) int size){
        Page<LikeDto> boards = likeService.getUserLikeBoards(userId, PageRequest.of(page, size));
        return ResponseEntity.ok(ApiResponse.success("사용자가 좋아요 누른 게시글", boards));
    }
}
