package com.kms.springboard.post.controller;

import com.kms.springboard.common.dto.ApiResponse;
import com.kms.springboard.post.dto.BoardDto;
import com.kms.springboard.post.service.BoardService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/api/boards")
public class BoardController {
    private final BoardService boardService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<BoardDto>>> getAllBoards(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,
            @RequestParam(defaultValue = "10") @Positive @Max(100) int size){
        Page<BoardDto> boards = boardService.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return ResponseEntity.ok(ApiResponse.success("게시글 목록 조회 성공" , boards));
    }

    @GetMapping("/{boardId}")
    public ResponseEntity<ApiResponse<BoardDto>> getBoard(@PathVariable Long boardId){
        return ResponseEntity.ok(ApiResponse.success("게시글 조회 성공", boardService.findById(boardId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BoardDto>> createBoard(@Valid @RequestBody BoardDto boardDto){
        BoardDto saved = boardService.save(boardDto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("게시글 작성 완료", saved));
    }

    @PutMapping("/{boardId}")
    public ResponseEntity<ApiResponse<BoardDto>> updateBoard(
            @PathVariable Long boardId,
            @Valid @RequestBody BoardDto boardDto){
        boardService.updateWithPassword(boardId, boardDto, boardDto.getPostPassword());
        return ResponseEntity.ok(ApiResponse.success("게시글 수정 완료", boardService.findById(boardId)));
    }

    @DeleteMapping("/{boardId}")
    public ResponseEntity<ApiResponse<Void>> deleteBoard(@PathVariable Long boardId){
        boardService.delete(boardId);
        return ResponseEntity.ok(ApiResponse.success("게시글 삭제 완료", null));
    }
}
