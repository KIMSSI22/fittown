package com.fittown.backend.board.post.service;

import com.fittown.backend.board.post.dto.PostRegion;
import com.fittown.backend.board.post.repository.PostRegionRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Component;

/**
 * 게시글 지역을 확인하고 상위 코드를 채운다.
 * 선택 안 함 / 시도 / 시도+시군구 / 시도+시군구+동 중 하나이며, 가장 낮은 단계만 보내도 된다.
 * 보낸 상위 코드가 있으면 실제 소속과 같아야 한다. 빈 문자열은 보내지 않은 것으로 본다.
 */
@Component
public class PostRegionResolver {

    private final PostRegionRepository repository;

    public PostRegionResolver(PostRegionRepository repository) {
        this.repository = repository;
    }

    public PostRegion resolve(String sidoCode, String sigunguCode, String admCode) {
        String sido = blankToNull(sidoCode);
        String sigungu = blankToNull(sigunguCode);
        String adm = blankToNull(admCode);

        if (adm != null) {
            requireFormat(adm, "\\d{10}", "행정동 코드는 숫자 10자리여야 합니다");
            String foundSigungu = repository.findSigunguCodeOfDong(adm)
                    .orElseThrow(() -> invalid("존재하지 않는 동이에요"));
            String foundSido = repository.findSidoCodeOfSigungu(foundSigungu)
                    .orElseThrow(() -> invalid("존재하지 않는 지역이에요"));
            requireSame(sigungu, foundSigungu);
            requireSame(sido, foundSido);
            return new PostRegion(foundSido, foundSigungu, adm);
        }
        if (sigungu != null) {
            requireFormat(sigungu, "\\d{5}", "시군구 코드는 숫자 5자리여야 합니다");
            String foundSido = repository.findSidoCodeOfSigungu(sigungu)
                    .orElseThrow(() -> invalid("존재하지 않는 시군구예요"));
            requireSame(sido, foundSido);
            return new PostRegion(foundSido, sigungu, null);
        }
        if (sido != null) {
            requireFormat(sido, "\\d{2}", "시도 코드는 숫자 2자리여야 합니다");
            if (!repository.sidoExists(sido)) {
                throw invalid("존재하지 않는 시도예요");
            }
            return new PostRegion(sido, null, null);
        }
        return PostRegion.NONE;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static void requireFormat(String value, String regex, String message) {
        if (!value.matches(regex)) {
            throw invalid(message);
        }
    }

    /** 보낸 상위 코드가 있으면 실제 소속과 같아야 한다 */
    private static void requireSame(String sent, String actual) {
        if (sent != null && !sent.equals(actual)) {
            throw invalid("선택한 지역의 시도, 시군구, 동이 서로 맞지 않아요");
        }
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}