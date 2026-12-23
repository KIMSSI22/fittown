package com.fittown.backend.board.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.post.repository.PostListRepository;
import org.junit.jupiter.api.Test;

class PostListPagingTest {

    private final PostListRepository repository = mock(PostListRepository.class);
    private final PostListService service = new PostListService(repository);

    @Test
    void 아주_큰_페이지를_요청하면_조회하지_않고_빈_목록을_준다() {
        when(repository.count(any())).thenReturn(5L);

        var response = service.list(Integer.MAX_VALUE, 10, null, null, null, null, null, null);

        assertThat(response.posts()).isEmpty();
        assertThat(response.total()).isEqualTo(5);
        verify(repository, never()).find(any(), anyInt(), anyInt());
    }

    @Test
    void 두_번째_페이지는_앞의_글을_건너뛰고_조회한다() {
        when(repository.count(any())).thenReturn(15L);

        service.list(2, 10, null, null, null, null, null, null);

        verify(repository).find(any(), org.mockito.ArgumentMatchers.eq(10), org.mockito.ArgumentMatchers.eq(10));
    }
}