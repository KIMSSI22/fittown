package com.fittown.backend.location.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.location.dto.SavedLocationRequest;
import com.fittown.backend.location.dto.SavedLocationResponse;
import com.fittown.backend.location.repository.LocationQueryRepository;
import com.fittown.backend.location.repository.LocationQueryRepository.RegionRow;
import com.fittown.backend.location.repository.SavedLocationRepository;
import com.fittown.backend.location.repository.SavedLocationRepository.Inserted;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SavedLocationServiceTest {

    private static final long USER = 1L;
    private static final double LAT = 36.3328;
    private static final double LNG = 127.4342;

    private SavedLocationRepository saved;
    private LocationQueryRepository query;
    private SavedLocationService service;

    @BeforeEach
    void setUp() {
        saved = mock(SavedLocationRepository.class);
        query = mock(LocationQueryRepository.class);
        service = new SavedLocationService(saved, query);
        when(query.findRegion(LAT, LNG)).thenReturn(Optional.of(new RegionRow("3011051500", "중앙동")));
    }

    @Test
    void 저장하면_이름_앞뒤_공백을_지우고_동_이름을_함께_돌려준다() {
        when(saved.insert(USER, "회사 근처", LAT, LNG)).thenReturn(new Inserted(7L, OffsetDateTime.now()));

        SavedLocationResponse result = service.save(USER, new SavedLocationRequest("  회사 근처 ", LAT, LNG));

        assertThat(result.id()).isEqualTo(7L);
        assertThat(result.alias()).isEqualTo("회사 근처");
        assertThat(result.dongName()).isEqualTo("중앙동");
    }

    @Test
    void 대전_밖이면_저장하지_않는다() {
        when(query.findRegion(37.5, 127.0)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.save(USER, new SavedLocationRequest("서울", 37.5, 127.0)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT);
        verify(saved, never()).insert(anyLong(), anyString(), anyDouble(), anyDouble());
    }

    @Test
    void 열_개가_차면_더_저장하지_않는다() {
        when(saved.countByUserId(USER)).thenReturn(SavedLocationService.MAX_COUNT);

        assertThatThrownBy(() -> service.save(USER, new SavedLocationRequest("새 위치", LAT, LNG)))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT);
    }

    @Test
    void 같은_이름이_있으면_409() {
        when(saved.existsAlias(USER, "회사 근처")).thenReturn(true);

        assertThatThrownBy(() -> service.save(USER, new SavedLocationRequest("회사 근처", LAT, LNG)))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.DUPLICATE);
    }

    @Test
    void 없거나_남의_위치를_지우면_404() {
        when(saved.delete(USER, 99L)).thenReturn(0);

        assertThatThrownBy(() -> service.delete(USER, 99L))
                .extracting(e -> ((BusinessException) e).getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
    }
}