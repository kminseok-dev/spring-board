package com.kms.springboard.post.repository;

import com.kms.springboard.post.entity.BoardEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoardRepository extends JpaRepository<BoardEntity, Long> {

    // 목록 DTO가 작성자 닉네임을 쓰므로 member를 같이 가져와 N+1을 막는다
    @Override
    @EntityGraph(attributePaths = "member")
    Page<BoardEntity> findAll(Pageable pageable);
}
