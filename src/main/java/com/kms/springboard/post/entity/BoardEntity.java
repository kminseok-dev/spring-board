package com.kms.springboard.post.entity;

import com.kms.springboard.member.entity.MemberEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "board")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor
public class BoardEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "board_id")
    private Long id;

    private String title;

    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private MemberEntity member;

    @Column(name = "postPassword", nullable = false, length = 60)
    private String postPassword;

    private LocalDateTime createDate;

    public void update(String title, String content) {
        this.title = title;
        this.content = content;

    }
    @PrePersist
    protected void onCreate() {
        this.createDate = LocalDateTime.now();
    }

}
