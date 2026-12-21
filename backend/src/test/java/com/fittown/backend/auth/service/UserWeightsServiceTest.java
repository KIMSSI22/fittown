package com.fittown.backend.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.auth.repository.UserWeightsRepository;
import com.fittown.backend.common.exception.BusinessException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserWeightsServiceTest {

    private UserWeightsRepository repository;
    private UserWeightsService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserWeightsRepository.class);
        service = new UserWeightsService(repository);
    }

    @Test
    void 저장한_적이_없으면_비어_있다() {
        when(repository.find(1L)).thenReturn(Optional.empty());

        assertEquals(Optional.empty(), service.get(1L));
    }

    @Test
    void 저장한_값을_돌려준다() {
        Weights saved = new Weights(1, 2, 3, 1, 2, 3);
        when(repository.find(1L)).thenReturn(Optional.of(saved));

        assertEquals(Optional.of(saved), service.get(1L));
    }

    @Test
    void 범위_안의_값은_저장한다() {
        Weights weights = new Weights(1, 2, 3, 1, 2, 3);

        service.save(1L, weights);

        verify(repository).save(1L, weights);
    }

    @Test
    void 범위_밖의_값이_하나라도_있으면_저장하지_않는다() {
        Weights[] invalid = {
            new Weights(0, 2, 2, 2, 2, 2),
            new Weights(2, 4, 2, 2, 2, 2),
            new Weights(2, 2, -1, 2, 2, 2),
            new Weights(2, 2, 2, 0, 2, 2),
            new Weights(2, 2, 2, 2, 5, 2),
            new Weights(2, 2, 2, 2, 2, 0),
        };
        for (Weights weights : invalid) {
            assertThrows(BusinessException.class, () -> service.save(1L, weights));
        }
        verify(repository, never()).save(anyLong(), any());
    }
}