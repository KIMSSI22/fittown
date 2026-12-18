package com.fittown.backend.board.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.board.comment.dto.CommentPageResponse;
import com.fittown.backend.board.comment.dto.CommentResponse;
import com.fittown.backend.board.comment.dto.CommentRow;
import com.fittown.backend.board.comment.repository.CommentRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommentServiceTest {

    private static final long POST = 1L;
    private static final long WRITER = 10L;   // 댓글 작성자
    private static final long OTHER = 20L;    // 다른 사용자

    private CommentRepository repository;
    private CommentService service;

    @BeforeEach
    void setUp() {
        repository = mock(CommentRepository.class);
        service = new CommentService(repository);
        when(repository.postExists(POST)).thenReturn(true);
    }

    private static CommentRow row(long id, Long parentId, long userId, boolean deleted) {
        return new CommentRow(id, parentId, userId, "닉네임" + userId, false, "내용" + id, deleted,
                LocalDateTime.of(2026, 12, 10, 10, 0).plusMinutes(id));
    }

    /** 최상위 댓글과 대댓글을 그대로 돌려주도록 저장소를 맞춘다 */
    private void given(long topLevelTotal, List<CommentRow> topLevel, List<CommentRow> replies) {
        when(repository.countAlive(POST)).thenReturn(5L);
        when(repository.countVisibleTopLevel(POST)).thenReturn(topLevelTotal);
        when(repository.findTopLevel(anyLong(), anyInt(), anyInt())).thenReturn(topLevel);
        when(repository.findReplies(topLevel.stream().map(CommentRow::id).toList())).thenReturn(replies);
    }

    @Test
    void 없는_글이면_404() {
        when(repository.postExists(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.list(99L, 1, 10, null, false))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }

    @Test
    void 대댓글은_부모_아래에_순서대로_붙고_대댓글에는_replies가_없다() {
        given(2, List.of(row(1, null, WRITER, false), row(2, null, OTHER, false)),
                List.of(row(3, 1L, OTHER, false), row(4, 2L, WRITER, false), row(5, 1L, WRITER, false)));

        List<CommentResponse> comments = service.list(POST, 1, 10, null, false).comments();

        assertThat(comments.get(0).replies()).extracting(CommentResponse::id).containsExactly(3L, 5L);
        assertThat(comments.get(1).replies()).extracting(CommentResponse::id).containsExactly(4L);
        assertThat(comments.get(0).replies().get(0).replies()).isNull();
    }

    @Test
    void 삭제된_최상위_댓글은_작성자와_내용을_숨기고_대댓글은_남긴다() {
        given(1, List.of(row(1, null, WRITER, true)), List.of(row(2, 1L, OTHER, false)));

        CommentResponse deleted = service.list(POST, 1, 10, WRITER, false).comments().get(0);

        assertThat(deleted.deleted()).isTrue();
        assertThat(deleted.nickname()).isNull();
        assertThat(deleted.content()).isNull();
        assertThat(deleted.canEdit()).isFalse();
        assertThat(deleted.canDelete()).isFalse();
        assertThat(deleted.replies()).extracting(CommentResponse::content).containsExactly("내용2");
    }

    @Test
    void 로그아웃이면_수정_삭제_모두_불가() {
        given(1, List.of(row(1, null, WRITER, false)), List.of());

        CommentResponse c = service.list(POST, 1, 10, null, false).comments().get(0);

        assertThat(c.canEdit()).isFalse();
        assertThat(c.canDelete()).isFalse();
    }

    @Test
    void 본인_댓글만_수정_삭제_가능() {
        given(2, List.of(row(1, null, WRITER, false), row(2, null, OTHER, false)), List.of());

        List<CommentResponse> comments = service.list(POST, 1, 10, WRITER, false).comments();

        assertThat(comments.get(0).canEdit()).isTrue();
        assertThat(comments.get(0).canDelete()).isTrue();
        assertThat(comments.get(1).canEdit()).isFalse();
        assertThat(comments.get(1).canDelete()).isFalse();
    }

    @Test
    void 관리자는_남의_댓글을_삭제만_할_수_있다() {
        given(1, List.of(row(1, null, WRITER, false)), List.of());

        CommentResponse c = service.list(POST, 1, 10, OTHER, true).comments().get(0);

        assertThat(c.canEdit()).isFalse();
        assertThat(c.canDelete()).isTrue();
    }

    @Test
    void 다음_페이지가_있는지_계산한다() {
        given(11, List.of(row(1, null, WRITER, false)), List.of());

        CommentPageResponse first = service.list(POST, 1, 10, null, false);
        CommentPageResponse second = service.list(POST, 2, 10, null, false);

        assertThat(first.hasNext()).isTrue();
        assertThat(second.hasNext()).isFalse();
        assertThat(first.totalCount()).isEqualTo(5L);
        assertThat(first.topLevelTotal()).isEqualTo(11L);
        verify(repository).findTopLevel(POST, 10, 10);   // 2페이지는 10개 건너뛴다
    }

    @Test
    void 잘못된_page와_size는_범위_안으로_맞춘다() {
        given(3, List.of(), List.of());

        CommentPageResponse small = service.list(POST, 0, 0, null, false);
        CommentPageResponse big = service.list(POST, 1, 1000, null, false);

        assertThat(small.page()).isEqualTo(1);
        assertThat(small.size()).isEqualTo(1);
        assertThat(big.size()).isEqualTo(CommentService.MAX_SIZE);
    }

    @Test
    void 범위를_넘은_페이지는_조회하지_않고_빈_목록을_준다() {
        given(3, List.of(), List.of());

        CommentPageResponse page = service.list(POST, Integer.MAX_VALUE, 10, null, false);

        assertThat(page.comments()).isEmpty();
        assertThat(page.hasNext()).isFalse();
        verify(repository, never()).findTopLevel(anyLong(), anyInt(), anyInt());
    }
}