package com.kms.springboard.post.controller;

import com.kms.springboard.auth.jwt.JwtTokenProvider;
import com.kms.springboard.auth.service.TokenService;
import com.kms.springboard.config.SecurityConfig;
import com.kms.springboard.post.service.BoardService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BoardController.class)
@Import(SecurityConfig.class)
class BoardControllerSecurityTest {

    @Autowired MockMvc mvc;
    @MockitoBean BoardService boardService;
    @MockitoBean JwtTokenProvider jwtTokenProvider;
    @MockitoBean TokenService tokenService;

    @Test
    void 게시글_목록은_토큰_없이_조회된다() throws Exception {
        when(boardService.findAll(any())).thenReturn(Page.empty());

        mvc.perform(get("/api/boards")).andExpect(status().isOk());
    }

    @Test
    void 토큰_없이_글을_쓰면_401() throws Exception {
        mvc.perform(post("/api/boards").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 없는_글은_404와_공통_응답_포맷() throws Exception {
        when(boardService.findById(99L)).thenThrow(new EntityNotFoundException("게시글을 찾을 수 없습니다: 99"));

        mvc.perform(get("/api/boards/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void 페이지_크기_상한을_넘으면_400() throws Exception {
        mvc.perform(get("/api/boards").param("size", "1000"))
                .andExpect(status().isBadRequest());
    }
}
