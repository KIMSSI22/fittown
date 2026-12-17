package com.fittown.backend.region.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.region.repository.SavedRegionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;

class SavedRegionServiceTest {

    private static final long USER = 1L;
    private static final String CODE = "3017000000";

    private final SavedRegionRepository repository = mock(SavedRegionRepository.class);
    private final SavedRegionService service = new SavedRegionService(repository);

    @Test
    void 행정동_코드_형식이_틀리면_거부() {
        assertThatThrownBy(() -> service.add(USER, "301700")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.add(USER, null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.remove(USER, "abc")).isInstanceOf(BusinessException.class);
        verify(repository, never()).insert(anyLong(), anyString());
    }

    @Test
    void 없는_지역은_저장할_수_없다() {
        when(repository.regionExists(CODE)).thenReturn(false);

        assertThatThrownBy(() -> service.add(USER, CODE)).isInstanceOf(BusinessException.class);
        verify(repository, never()).insert(anyLong(), anyString());
    }

    @Test
    void 이미_저장한_지역은_거부하고_개수는_확인하지_않는다() {
        when(repository.regionExists(CODE)).thenReturn(true);
        when(repository.exists(USER, CODE)).thenReturn(true);

        assertThatThrownBy(() -> service.add(USER, CODE)).isInstanceOf(BusinessException.class);
        verify(repository, never()).count(anyLong());
        verify(repository, never()).insert(anyLong(), anyString());
    }

    @Test
    void 열_개가_차_있으면_거부() {
        when(repository.regionExists(CODE)).thenReturn(true);
        when(repository.exists(USER, CODE)).thenReturn(false);
        when(repository.count(USER)).thenReturn(10);

        assertThatThrownBy(() -> service.add(USER, CODE)).isInstanceOf(BusinessException.class);
        verify(repository, never()).insert(anyLong(), anyString());
    }

    @Test
    void 아홉_개까지는_저장된다() {
        when(repository.regionExists(CODE)).thenReturn(true);
        when(repository.exists(USER, CODE)).thenReturn(false);
        when(repository.count(USER)).thenReturn(9);

        assertThatCode(() -> service.add(USER, CODE)).doesNotThrowAnyException();
        verify(repository).insert(USER, CODE);
    }

    @Test
    void 동시에_눌러_DB_제약에_걸리면_중복으로_처리() {
        when(repository.regionExists(CODE)).thenReturn(true);
        when(repository.exists(USER, CODE)).thenReturn(false);
        when(repository.count(USER)).thenReturn(0);
        doThrow(new DuplicateKeyException("uk_saved_region")).when(repository).insert(USER, CODE);

        assertThatThrownBy(() -> service.add(USER, CODE)).isInstanceOf(BusinessException.class);
    }

    @Test
    void 저장돼_있지_않아도_삭제는_오류가_아니다() {
        when(repository.delete(USER, CODE)).thenReturn(0);

        assertThatCode(() -> service.remove(USER, CODE)).doesNotThrowAnyException();
        verify(repository).delete(USER, CODE);
    }
}