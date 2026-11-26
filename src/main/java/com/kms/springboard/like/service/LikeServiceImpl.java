package com.kms.springboard.like.service;

import com.kms.springboard.like.dto.LikeDto;
import com.kms.springboard.like.entity.LikeEntity;
import com.kms.springboard.like.repository.LikeRepository;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import com.kms.springboard.post.entity.BoardEntity;
import com.kms.springboard.post.repository.BoardRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class LikeServiceImpl implements LikeService {

    private final LikeRepository likeRepository;
    private final BoardRepository boardRepository;
    private final MemberRepository memberRepository;
    private final StringRedisTemplate redisTemplate;

    private static final String LIKE_COUNT_PREFIX = "board:like:count:";
    private static final Duration CACHE_TTL = Duration.ofHours(24);


    // 같은 사용자의 동시 요청은 uk_likes_board_user 위반 → GlobalExceptionHandler가 409로 응답
    @Override
    public boolean toggleLike(Long boardId, String userId) {
        boolean liked;
        if (likeRepository.existsByBoardIdAndUserId(boardId, userId)) {
            likeRepository.deleteByBoardIDAndUserId(boardId, userId);
            liked = false;
        } else {
            addLike(boardId, userId);
            liked = true;
        }
        evictLikeCount(boardId);
        return liked;
    }

    @Override
    @Transactional(readOnly = true)
    public Long getLikeCount(Long boardId) {
        String cacheKey = LIKE_COUNT_PREFIX + boardId;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if(cached != null) {
            return Long.parseLong(cached);
        }

        long count = likeRepository.countByBoardId(boardId);
        redisTemplate.opsForValue().set(cacheKey, String.valueOf(count), CACHE_TTL);
        return count;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LikeDto> getLikeUsers(Long boardId, Pageable pageable) {
        return likeRepository.findByBoardId(boardId, pageable).map(LikeDto::convertToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LikeDto> getUserLikeBoards(String userId, Pageable pageable) {
        return likeRepository.findByUserId(userId, pageable).map(LikeDto::convertToDto);
    }

    @Override
    public void deleteAllByBoardId(Long boardId) {
        likeRepository.deleteAllByBoardId(boardId);
        evictLikeCount(boardId);
    }

    private void addLike(Long boardId, String userId) {
        BoardEntity board = boardRepository.findById(boardId)
                .orElseThrow(() -> new EntityNotFoundException("게시글을 찾을 수 없습니다"));
        MemberEntity member = memberRepository.findByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("사용자를 찾을 수 없습니다"));

        likeRepository.save(LikeEntity.builder()
                .board(board)
                .member(member)
                .userId(userId)
                .build());
    }

    // 캐시가 없을 때 INCR하면 실제 개수와 무관하게 1부터 시작하므로, 변경 시에는 지우고 다음 조회에서 DB로 다시 센다.
    // 커밋 전에 지우면 그 사이 조회가 이전 개수를 다시 캐시할 수 있어 커밋 후에 지운다.
    // ponytail: 커밋 직전에 DB를 읽은 조회가 삭제 뒤에 캐시를 쓰는 좁은 경합은 남는다(TTL로 회복). 정확도가 중요해지면 버전 키나 Redis 원자 연산으로 바꾼다
    private void evictLikeCount(Long boardId) {
        String key = LIKE_COUNT_PREFIX + boardId;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            redisTemplate.delete(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                redisTemplate.delete(key);
            }
        });
    }
}
