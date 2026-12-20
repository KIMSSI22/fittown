package com.fittown.backend.board.comment.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.comment.dto.CommentInfo;
import com.fittown.backend.board.comment.dto.CommentUpdateRequest;
import com.fittown.backend.board.comment.repository.CommentRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommentEditTest {

    private static final long WRITER = 10L;   // 댓글 작성자
    private static final long OTHER = 20L;    // 다른 사용자

    private CommentRepository repository;
    private CommentService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommentRepository.class);
        service = new CommentService(repository);
        when(repository.findInfo(1L)).thenReturn(Optional.of(new CommentInfo(1L, 3L, null, WRITER, false)));
        when(repository.findInfo(2L)).thenReturn(Optional.of(new CommentInfo(2L, 3L, null, WRITER, true)));
        when(repository.findInfo(99L)).thenReturn(Optional.empty());
    }

    private static void assertError(ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(code);
    }

    // ───── 수정 ─────

    @Test
    void 본인은_수정할_수_있고_앞뒤_공백을_뺀다() {
        service.update(1L, WRITER, new CommentUpdateRequest(" 수정한 내용 "));

        verify(repository).updateContent(1L, "수정한 내용");
    }

    @Test
    void 남의_댓글은_관리자도_수정할_수_없다() {
        assertError(() -> service.update(1L, OTHER, new CommentUpdateRequest("수정")), ErrorCode.FORBIDDEN);
        verify(repository, never()).updateContent(anyLong(), anyString());
    }

    @Test
    void 없거나_삭제된_댓글은_수정하면_404() {
        assertError(() -> service.update(99L, WRITER, new CommentUpdateRequest("수정")), ErrorCode.NOT_FOUND);
        assertError(() -> service.update(2L, WRITER, new CommentUpdateRequest("수정")), ErrorCode.NOT_FOUND);
    }

    @Test
    void 수정_내용이_비었거나_500자를_넘으면_400() {
        assertError(() -> service.update(1L, WRITER, new CommentUpdateRequest("  ")), ErrorCode.INVALID_INPUT);
        assertError(() -> service.update(1L, WRITER, new CommentUpdateRequest("가".repeat(501))),
                ErrorCode.INVALID_INPUT);
        assertError(() -> service.update(1L, WRITER, null), ErrorCode.INVALID_INPUT);
        verify(repository, never()).updateContent(anyLong(), anyString());
    }

    // ───── 삭제 ─────

    @Test
    void 본인은_삭제할_수_있다() {
        service.delete(1L, WRITER, false);

        verify(repository).softDelete(1L);
    }

    @Test
    void 관리자는_남의_댓글도_삭제할_수_있다() {
        service.delete(1L, OTHER, true);

        verify(repository).softDelete(1L);
    }

    @Test
    void 남의_댓글을_삭제하면_403() {
        assertError(() -> service.delete(1L, OTHER, false), ErrorCode.FORBIDDEN);
        verify(repository, never()).softDelete(anyLong());
    }

    @Test
    void 이미_삭제된_댓글은_다시_삭제해도_오류_없이_넘어간다() {
        service.delete(2L, WRITER, false);

        verify(repository, never()).softDelete(anyLong());
    }

    @Test
    void 없는_댓글을_삭제하면_404() {
        assertError(() -> service.delete(99L, WRITER, true), ErrorCode.NOT_FOUND);
    }
}