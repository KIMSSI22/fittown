package com.fittown.backend.board.post.service;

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

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostCreateRequest;
import com.fittown.backend.board.post.dto.PostOwner;
import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostEditRepository;
import com.fittown.backend.board.post.repository.PostRepository;
import com.fittown.backend.common.exception.BusinessException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PostEditTest {

    private static final long POST_ID = 7L;
    private static final long AUTHOR = 1L;
    private static final long OTHER = 2L;

    private PostEditRepository editRepository;
    private PostService service;

    @BeforeEach
    void setUp() {
        editRepository = mock(PostEditRepository.class);
        PostRegionResolver resolver = mock(PostRegionResolver.class);
        when(resolver.resolve(any(), any(), any())).thenReturn(PostRegion.NONE);
        service = new PostService(mock(PostRepository.class), resolver,
                new PostContentSanitizer(), editRepository);

        givenPost(AUTHOR, false);
        when(editRepository.update(anyLong(), any(), any(), anyString(), anyString(), anyBoolean()))
                .thenReturn(true);
        when(editRepository.softDelete(POST_ID)).thenReturn(true);
    }

    private void givenPost(long authorId, boolean notice) {
        when(editRepository.findOwner(POST_ID)).thenReturn(Optional.of(new PostOwner(authorId, notice)));
    }

    private static PostCreateRequest request(String title, boolean notice) {
        return new PostCreateRequest("LIVING", null, null, null, title, "<p>내용</p>", notice);
    }

    @Test
    void 작성자는_글을_수정할_수_있다() {
        service.update(POST_ID, AUTHOR, false, request(" 새 제목 ", false));

        verify(editRepository).update(eq(POST_ID), eq(PostCategory.LIVING), eq(PostRegion.NONE),
                eq("새 제목"), eq("<p>내용</p>"), eq(false));
    }

    @Test
    void 없거나_삭제된_글은_수정도_삭제도_404() {
        when(editRepository.findOwner(99L)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.update(99L, AUTHOR, false, request("제목", false)));
        assertThrows(BusinessException.class, () -> service.delete(99L, AUTHOR, false));
    }

    @Test
    void 남의_글은_관리자도_수정할_수_없다() {
        assertThrows(BusinessException.class, () -> service.update(POST_ID, OTHER, false, request("제목", false)));
        assertThrows(BusinessException.class, () -> service.update(POST_ID, OTHER, true, request("제목", false)));
        verify(editRepository, never()).update(anyLong(), any(), any(), anyString(), anyString(), anyBoolean());
    }

    @Test
    void 일반_사용자는_공지_여부를_바꿀_수_없다() {
        assertThrows(BusinessException.class, () -> service.update(POST_ID, AUTHOR, false, request("제목", true)));

        givenPost(AUTHOR, true);
        assertThrows(BusinessException.class, () -> service.update(POST_ID, AUTHOR, false, request("제목", false)));
    }

    @Test
    void 관리자는_자기_글의_공지_여부를_바꿀_수_있다() {
        service.update(POST_ID, AUTHOR, true, request("제목", true));

        verify(editRepository).update(eq(POST_ID), any(), any(), anyString(), anyString(), eq(true));
    }

    @Test
    void 공지_글의_공지_여부를_유지한_수정은_가능하다() {
        givenPost(AUTHOR, true);

        service.update(POST_ID, AUTHOR, false, request("제목", true));

        verify(editRepository).update(eq(POST_ID), any(), any(), anyString(), anyString(), eq(true));
    }

    @Test
    void 수정_내용이_올바르지_않으면_저장하지_않는다() {
        assertThrows(BusinessException.class, () -> service.update(POST_ID, AUTHOR, false, request("  ", false)));
        verify(editRepository, never()).update(anyLong(), any(), any(), anyString(), anyString(), anyBoolean());
    }

    @Test
    void 작성자와_관리자는_삭제할_수_있다() {
        service.delete(POST_ID, AUTHOR, false);
        service.delete(POST_ID, OTHER, true);

        verify(editRepository, org.mockito.Mockito.times(2)).softDelete(POST_ID);
    }

    @Test
    void 다른_사용자는_삭제할_수_없다() {
        assertThrows(BusinessException.class, () -> service.delete(POST_ID, OTHER, false));
        verify(editRepository, never()).softDelete(anyLong());
    }
}