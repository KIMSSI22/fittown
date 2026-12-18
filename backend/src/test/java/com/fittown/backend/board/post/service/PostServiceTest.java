package com.fittown.backend.board.post.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostEditRepository;
import com.fittown.backend.board.post.repository.PostRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.board.post.dto.PostDetailResponse;
import com.fittown.backend.board.post.dto.PostDetailRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.time.LocalDateTime;
import java.util.Optional;

class PostServiceTest {

    private PostRepository repository;
    private PostRegionResolver resolver;
    private PostService service;

    @BeforeEach
    void setUp() {
        repository = mock(PostRepository.class);
        resolver = mock(PostRegionResolver.class);
        service = new PostService(repository, resolver, new PostContentSanitizer(), mock(PostEditRepository.class));
        when(resolver.resolve(any(), any(), any())).thenReturn(PostRegion.NONE);
        when(repository.insert(anyLong(), any(), any(), anyString(), anyString(), anyBoolean()))
                .thenReturn(7L);
    }

    private static PostCreateRequest request(String category, String title, String content, boolean notice) {
        return new PostCreateRequest(category, null, null, null, title, content, notice);
    }

    @Test
    void 정상_작성하면_새_id를_돌려준다() {
        long id = service.create(1L, false, request("LIVING", " 제목 ", "<p>내용</p>", false));

        assertEquals(7L, id);
        verify(repository).insert(eq(1L), eq(PostCategory.LIVING), eq(PostRegion.NONE),
                eq("제목"), eq("<p>내용</p>"), eq(false));
    }

    @Test
    void 위험한_태그는_제거되어_저장된다() {
        service.create(1L, false, request("ETC", "제목", "<p>안녕</p><script>alert(1)</script>", false));

        ArgumentCaptor<String> content = ArgumentCaptor.forClass(String.class);
        verify(repository).insert(anyLong(), any(), any(), anyString(), content.capture(), anyBoolean());
        assertFalse(content.getValue().contains("script"));
    }

    @Test
    void 말머리가_없거나_잘못되면_오류() {
        assertThrows(BusinessException.class, () -> service.create(1L, false, request(null, "제목", "<p>내용</p>", false)));
        assertThrows(BusinessException.class, () -> service.create(1L, false, request("NOPE", "제목", "<p>내용</p>", false)));
    }

    @Test
    void 제목이_비었거나_100자를_넘으면_오류() {
        assertThrows(BusinessException.class, () -> service.create(1L, false, request("ETC", "   ", "<p>내용</p>", false)));
        assertThrows(BusinessException.class,
                () -> service.create(1L, false, request("ETC", "가".repeat(101), "<p>내용</p>", false)));
        service.create(1L, false, request("ETC", "가".repeat(100), "<p>내용</p>", false));
    }

    @Test
    void 내용이_비었으면_오류() {
        assertThrows(BusinessException.class, () -> service.create(1L, false, request("ETC", "제목", null, false)));
        assertThrows(BusinessException.class, () -> service.create(1L, false, request("ETC", "제목", "<p> </p>", false)));
    }

    @Test
    void 내용_글자수가_3000자를_넘으면_오류() {
        assertThrows(BusinessException.class,
                () -> service.create(1L, false, request("ETC", "제목", "<p>" + "가".repeat(3001) + "</p>", false)));
        service.create(1L, false, request("ETC", "제목", "<p>" + "가".repeat(3000) + "</p>", false));
    }

    @Test
    void 일반_사용자는_공지를_쓸_수_없다() {
        assertThrows(BusinessException.class,
                () -> service.create(1L, false, request("ETC", "제목", "<p>내용</p>", true)));
        verify(repository, never()).insert(anyLong(), any(), any(), anyString(), anyString(), anyBoolean());
    }

    @Test
    void 관리자는_공지를_쓸_수_있다() {
        service.create(1L, true, request("ETC", "제목", "<p>내용</p>", true));

        verify(repository).insert(eq(1L), eq(PostCategory.ETC), any(), eq("제목"), anyString(), eq(true));
    }

    @Test
    void 지역_검증에_실패하면_저장하지_않는다() {
        when(resolver.resolve(any(), any(), any()))
                .thenThrow(new BusinessException(com.fittown.backend.common.exception.ErrorCode.INVALID_INPUT, "x"));

        assertThrows(BusinessException.class,
                () -> service.create(1L, false, request("ETC", "제목", "<p>내용</p>", false)));
        verify(repository, never()).insert(anyLong(), any(), any(), anyString(), anyString(), anyBoolean());
    }

    private static PostDetailRow row(long authorId) {
        return new PostDetailRow(7L, "LIVING", false, "제목", "<p>내용</p>",
                null, null, null, null, null, null,
                authorId, "작성자", 3, 0, LocalDateTime.now(), null);
    }

    private void givenPostExists(long authorId) {
        when(repository.increaseViewCount(7L)).thenReturn(true);
        when(repository.findDetail(7L)).thenReturn(Optional.of(row(authorId)));
    }

    @Test
    void 없거나_삭제된_글이면_404() {
        when(repository.increaseViewCount(99L)).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.getDetail(99L, null, false));
        verify(repository, never()).findDetail(anyLong());
    }

    @Test
    void 작성자_본인은_수정과_삭제가_가능하다() {
        givenPostExists(1L);

        PostDetailResponse response = service.getDetail(7L, 1L, false);

        assertTrue(response.canEdit());
        assertTrue(response.canDelete());
    }

    @Test
    void 다른_사용자는_수정도_삭제도_못_한다() {
        givenPostExists(1L);

        PostDetailResponse response = service.getDetail(7L, 2L, false);

        assertFalse(response.canEdit());
        assertFalse(response.canDelete());
    }

    @Test
    void 관리자는_남의_글을_삭제만_할_수_있다() {
        givenPostExists(1L);

        PostDetailResponse response = service.getDetail(7L, 2L, true);

        assertFalse(response.canEdit());
        assertTrue(response.canDelete());
    }

    @Test
    void 비로그인이면_수정도_삭제도_못_한다() {
        givenPostExists(1L);

        PostDetailResponse response = service.getDetail(7L, null, false);

        assertFalse(response.canEdit());
        assertFalse(response.canDelete());
    }

    @Test
    void countView가_false면_조회수를_올리지_않는다() {
        when(repository.findDetail(7L)).thenReturn(Optional.of(row(1L)));

        PostDetailResponse response = service.getDetail(7L, 1L, false, false);

        assertTrue(response.canEdit());
        verify(repository, never()).increaseViewCount(anyLong());
    }

    @Test
    void countView가_false여도_없는_글이면_404() {
        when(repository.findDetail(99L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.getDetail(99L, null, false, false));
    }
}