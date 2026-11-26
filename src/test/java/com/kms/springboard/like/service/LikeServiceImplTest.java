package com.kms.springboard.like.service;

import com.kms.springboard.like.repository.LikeRepository;
import com.kms.springboard.member.entity.MemberEntity;
import com.kms.springboard.member.repository.MemberRepository;
import com.kms.springboard.post.entity.BoardEntity;
import com.kms.springboard.post.repository.BoardRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class LikeServiceImplTest {

    @Test
    void 좋아요를_누르면_캐시를_INCR하지_않고_지운다() {
        LikeRepository likeRepository = mock(LikeRepository.class);
        BoardRepository boardRepository = mock(BoardRepository.class);
        MemberRepository memberRepository = mock(MemberRepository.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);

        when(likeRepository.existsByBoardIdAndUserId(1L, "alice")).thenReturn(false);
        when(boardRepository.findById(1L)).thenReturn(Optional.of(mock(BoardEntity.class)));
        when(memberRepository.findByUserId("alice")).thenReturn(Optional.of(mock(MemberEntity.class)));

        new LikeServiceImpl(likeRepository, boardRepository, memberRepository, redis).toggleLike(1L, "alice");

        // 캐시가 비어 있을 때 INCR하면 실제 개수와 무관하게 1이 된다
        verify(ops, never()).increment(anyString());
        verify(redis).delete("board:like:count:1");
    }
}
