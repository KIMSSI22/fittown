package com.fittown.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/**
 * 챗봇 질문을 AI가 해석한 결과. AI는 여기까지만 하고, 실제 답은 백엔드가 조회해서 만든다.
 * 해당 없는 글자 값은 null 대신 빈 문자열("")로 받는다.
 */
public record ChatIntent(
        @JsonPropertyDescription("질문 종류") Type type,
        @JsonPropertyDescription("PLACE_RECOMMEND일 때 찾을 장소. 종류면 짧은 일반 명사(유치원, 대형마트), 상호면 상호(트레이더스). 여러 곳이면 하나씩 나눠 최대 3개. 아니면 빈 목록")
        List<String> placeKeywords,
        @JsonPropertyDescription("질문에 나온 대전의 구. 구를 말하지 않았으면 ALL") District district,
        @JsonPropertyDescription("TRAFFIC일 때 출발지 이름. 아니면 빈 문자열") String origin,
        @JsonPropertyDescription("TRAFFIC일 때 도착지 이름. 아니면 빈 문자열") String destination) {

    public enum Type {
        /** 우리 DB에 없는 장소와 가까운 동네 (유치원, 대형마트 등) */
        PLACE_RECOMMEND,
        /** 우리 DB의 6개 항목으로 답할 수 있는 동네 추천 */
        INFRA_RECOMMEND,
        /** 두 장소 사이의 자동차 이동 시간, 막히는 정도 */
        TRAFFIC,
        /** 답할 수 없는 질문 */
        UNSUPPORTED
    }

    /** 대전의 구. sigunguCode는 sigungus 테이블의 코드 (ALL이면 null = 대전 전체) */
    public enum District {
        ALL(null),
        DONG_GU("30110"),
        JUNG_GU("30140"),
        SEO_GU("30170"),
        YUSEONG_GU("30200"),
        DAEDEOK_GU("30230");

        private final String sigunguCode;

        District(String sigunguCode) {
            this.sigunguCode = sigunguCode;
        }

        public String sigunguCode() {
            return sigunguCode;
        }
    }
}