package com.kms.springboard.post.service;

import com.kms.springboard.comment.repository.CommentRepository;
import com.kms.springboard.common.SecurityUtils;
import com.kms.springboard.like.service.LikeService;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import com.kms.springboard.post.dto.BoardDto;
import com.kms.springboard.post.entity.BoardEntity;
import com.kms.springboard.post.repository.BoardRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BoardServiceImpl implements BoardService {

    private final BoardRepository boardRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberRepository memberRepository;
    private final CommentRepository commentRepository;
    private final LikeService likeService;

    @Override
    public BoardDto save(BoardDto boardDto) {
        String userId = SecurityUtils.getCurrentUserId();

        MemberEntity member = memberRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("회원 없음"));

        BoardEntity buildEntity = BoardEntity.builder()
                .title(boardDto.getTitle())
                .member(member)
                .content(boardDto.getContent())
                .postPassword(passwordEncoder.encode(boardDto.getPostPassword()))
                .build();

        return convertToDto(boardRepository.save(buildEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BoardDto> findAll(Pageable pageable) {
        return boardRepository.findAll(pageable).map(this::convertToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public BoardDto findById(Long id) {
        return convertToDto(findBoard(id));
    }

    @Override
    public void delete(Long id) {
        BoardEntity boardEntity = findBoard(id);
        checkOwner(boardEntity, "작성자만 게시글을 삭제할 수 있습니다");

        // 댓글·좋아요가 board를 FK로 참조하므로 먼저 지워야 글이 삭제된다
        commentRepository.deleteAllByBoardId(id);
        likeService.deleteAllByBoardId(id);
        boardRepository.delete(boardEntity);
    }

    @Override
    public void updateWithPassword(Long boardId, BoardDto updateBoardDto, String rawPostPassword) {
        BoardEntity boardEntity = findBoard(boardId);
        checkOwner(boardEntity, "해당 게시물 작성자가 아닙니다");

        if(!passwordEncoder.matches(rawPostPassword, boardEntity.getPostPassword())) {
            throw new AccessDeniedException("비밀번호가 일치하지 않습니다");
        }
        boardEntity.update(updateBoardDto.getTitle(), updateBoardDto.getContent());
    }

    private BoardEntity findBoard(Long id) {
        return boardRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("게시글을 찾을 수 없습니다: " + id));
    }

    private void checkOwner(BoardEntity board, String deniedMessage) {
        if(!Objects.equals(board.getMember().getUserId(), SecurityUtils.getCurrentUserId())) {
            throw new AccessDeniedException(deniedMessage);
        }
    }

    private BoardDto convertToDto(BoardEntity entity) {
        return BoardDto.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .writer(entity.getMember().getNickname())
                .createDate(entity.getCreateDate())
                .build();
    }
}
