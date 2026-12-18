package com.fittown.backend.board.post.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostListCondition;
import com.fittown.backend.board.post.dto.PostListResponse;
import com.fittown.backend.board.post.dto.PostSearchType;
import com.fittown.backend.board.post.repository.PostListRepository;
import com.fittown.backend.common.exception.BusinessException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PostListServiceTest {

    private PostListRepository repository;
    private PostListService service;

    @BeforeEach
    void setUp() {
        repository = mock(PostListRepository.class);
        service = new PostListService(repository);
        when(repository.findNotices()).thenReturn(List.of());
        when(repository.find(any(), anyInt(), anyInt())).thenReturn(List.of());
    }

    private PostListResponse list(int page, int size, String category, String searchType, String keyword) {
        return service.list(page, size, category, null, null, null, searchType, keyword);
    }

    @Test
    void 알_수_없는_말머리나_검색_범위는_오류() {
        assertThrows(BusinessException.class, () -> list(1, 10, "NOPE", null, null));
        assertThrows(BusinessException.class, () -> list(1, 10, null, "NOPE", null));
    }

    @Test
    void 검색어가_100자를_넘으면_오류() {
        assertThrows(BusinessException.class, () -> list(1, 10, null, null, "가".repeat(101)));
    }

    @Test
    void 조건을_정리해_조회한다() {
        when(repository.count(any())).thenReturn(1L);

        service.list(1, 10, "LIVING", " 30 ", "", null, "TITLE", " 둔산 ");

        ArgumentCaptor<PostListCondition> captor = ArgumentCaptor.forClass(PostListCondition.class);
        verify(repository).count(captor.capture());
        PostListCondition condition = captor.getValue();
        assertEquals(PostCategory.LIVING, condition.category());
        assertEquals("30", condition.sidoCode());
        assertNull(condition.sigunguCode());
        assertEquals(PostSearchType.TITLE, condition.searchType());
        assertEquals("둔산", condition.keyword());
    }

    @Test
    void 검색_범위를_안_보내면_전체_검색() {
        when(repository.count(any())).thenReturn(1L);

        list(1, 10, null, null, "둔산");

        ArgumentCaptor<PostListCondition> captor = ArgumentCaptor.forClass(PostListCondition.class);
        verify(repository).count(captor.capture());
        assertEquals(PostSearchType.ALL, captor.getValue().searchType());
    }

    @Test
    void 페이지_번호로_조회_위치를_계산하고_전체_페이지_수를_구한다() {
        when(repository.count(any())).thenReturn(25L);

        PostListResponse response = list(3, 10, null, null, null);

        verify(repository).find(any(), eq(10), eq(20));
        assertEquals(25, response.total());
        assertEquals(3, response.totalPages());
        assertEquals(3, response.page());
    }

    @Test
    void 잘못된_page와_size는_범위_안으로_맞춘다() {
        when(repository.count(any())).thenReturn(5L);

        PostListResponse response = list(0, 1000, null, null, null);

        assertEquals(1, response.page());
        assertEquals(PostListService.MAX_SIZE, response.size());
        verify(repository).find(any(), eq(PostListService.MAX_SIZE), eq(0));
    }

    @Test
    void 결과가_없으면_목록을_조회하지_않고_페이지_수는_0() {
        when(repository.count(any())).thenReturn(0L);

        PostListResponse response = list(1, 10, null, null, null);

        assertEquals(0, response.totalPages());
        verify(repository, never()).find(any(), anyInt(), anyInt());
    }
}