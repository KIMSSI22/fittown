package com.fittown.backend.board.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.comment.dto.CommentCreateRequest;
import com.fittown.backend.board.comment.dto.CommentInfo;
import com.fittown.backend.board.comment.repository.CommentRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommentCreateTest {

    private static final long POST = 1L;
    private static final long USER = 10L;

    private CommentRepository repository;
    private CommentService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommentRepository.class);
        service = new CommentService(repository);
        when(repository.postExists(POST)).thenReturn(true);
        when(repository.insert(anyLong(), anyLong(), any(), anyString())).thenReturn(321L);
    }

    /** 예외의 ErrorCode 를 확인하고, 저장은 하지 않았는지 본다 */
    private void assertRejected(long postId, CommentCreateRequest request, ErrorCode code) {
        assertThatThrownBy(() -> service.create(postId, USER, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(code);
        verify(repository, never()).insert(anyLong(), anyLong(), any(), anyString());
    }

    @Test
    void 최상위_댓글은_앞뒤_공백을_빼고_저장한다() {
        long id = service.create(POST, USER, new CommentCreateRequest("  좋은 정보 감사합니다 \n", null));

        assertThat(id).isEqualTo(321L);
        verify(repository).insert(POST, USER, null, "좋은 정보 감사합니다");
    }

    @Test
    void 같은_글의_최상위_댓글에는_답글을_달_수_있다() {
        when(repository.findInfo(5L)).thenReturn(Optional.of(new CommentInfo(5L, POST, null, 20L, false)));

        service.create(POST, USER, new CommentCreateRequest("답글", 5L));

        verify(repository).insert(POST, USER, 5L, "답글");
    }

    @Test
    void 없거나_삭제된_글이면_404() {
        when(repository.postExists(99L)).thenReturn(false);

        assertRejected(99L, new CommentCreateRequest("내용", null), ErrorCode.NOT_FOUND);
    }

    @Test
    void 내용이_비었거나_공백뿐이면_400() {
        assertRejected(POST, new CommentCreateRequest(null, null), ErrorCode.INVALID_INPUT);
        assertRejected(POST, new CommentCreateRequest("   \n ", null), ErrorCode.INVALID_INPUT);
        assertRejected(POST, null, ErrorCode.INVALID_INPUT);
    }

    @Test
    void 내용은_500자까지_되고_501자는_400() {
        service.create(POST, USER, new CommentCreateRequest("가".repeat(500), null));

        assertThatThrownBy(() -> service.create(POST, USER, new CommentCreateRequest("가".repeat(501), null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 대댓글에는_답글을_달_수_없다() {
        when(repository.findInfo(6L)).thenReturn(Optional.of(new CommentInfo(6L, POST, 5L, 20L, false)));

        assertRejected(POST, new CommentCreateRequest("답글의 답글", 6L), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 다른_글의_댓글이나_없는_댓글에는_답글을_달_수_없다() {
        when(repository.findInfo(7L)).thenReturn(Optional.of(new CommentInfo(7L, 2L, null, 20L, false)));
        when(repository.findInfo(8L)).thenReturn(Optional.empty());

        assertRejected(POST, new CommentCreateRequest("답글", 7L), ErrorCode.INVALID_INPUT);
        assertRejected(POST, new CommentCreateRequest("답글", 8L), ErrorCode.INVALID_INPUT);
    }

    @Test
    void 삭제된_댓글에는_답글을_달_수_없다() {
        when(repository.findInfo(9L)).thenReturn(Optional.of(new CommentInfo(9L, POST, null, 20L, true)));

        assertRejected(POST, new CommentCreateRequest("답글", 9L), ErrorCode.INVALID_INPUT);
    }
}