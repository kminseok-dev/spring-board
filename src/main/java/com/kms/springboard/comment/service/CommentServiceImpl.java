package com.kms.springboard.comment.service;

import com.kms.springboard.comment.dto.CommentDto;
import com.kms.springboard.comment.entity.CommentEntity;
import com.kms.springboard.comment.repository.CommentRepository;
import com.kms.springboard.common.SecurityUtils;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.service.MemberService;
import com.kms.springboard.post.entity.BoardEntity;
import com.kms.springboard.post.repository.BoardRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CommentServiceImpl implements CommentService {
    private final CommentRepository commentRepository;
    private final BoardRepository boardRepository;
    private final MemberService memberService;


    @Override
    public CommentDto createComment(Long boardId,CommentDto request) {
        String userId = SecurityUtils.getCurrentUserId();
        BoardEntity board = boardRepository.findById(boardId)
                .orElseThrow(() -> new EntityNotFoundException("게시글을 찾을 수 없습니다"));
        MemberEntity member = memberService.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자를 찾을 수 없습니다"));
        CommentEntity buildComment = CommentEntity.builder()
                .content(request.getContent())
                .writer(userId)
                .board(board)
                .member(member)
                .userId(userId)
                .build();

        return convertToDto(commentRepository.save(buildComment));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CommentDto> findByBoardId(Long boardId, Pageable pageable) {
        return commentRepository.findCommentsByBoardId(boardId, pageable).map(this::convertToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CommentDto> findByUserId(String userId, Pageable pageable) {
        return commentRepository.findCommentsByUserId(userId, pageable).map(this::convertToDto);
    }

    @Override
    public CommentDto updateComment(Long commentId, CommentDto commentDto) {
        CommentEntity commentEntity = findOwnedComment(commentId, "해당 작성자만 수정할 수 있습니다");
        commentEntity.update(commentDto.getContent());
        return convertToDto(commentEntity);
    }

    @Override
    public void deleteComment(Long commentId) {
        commentRepository.delete(findOwnedComment(commentId, "해당 작성자만 삭제할 수 있습니다"));
    }

    // 인증 확인을 먼저 해서 미인증 요청은 401, 남의 댓글은 403, 없는 댓글은 404
    private CommentEntity findOwnedComment(Long commentId, String deniedMessage) {
        String userId = SecurityUtils.getCurrentUserId();
        CommentEntity comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new EntityNotFoundException("해당 댓글이 존재하지 않습니다"));
        if(!userId.equals(comment.getWriter())) {
            throw new AccessDeniedException(deniedMessage);
        }
        return comment;
    }

    private CommentDto convertToDto(CommentEntity entity) {
        return CommentDto.builder()
                .id(entity.getCommentId())
                .content(entity.getContent())
                .writer(entity.getWriter())
                .memberId(entity.getMember().getId())
                .userId(entity.getUserId())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
