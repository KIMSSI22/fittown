```mermaid
erDiagram
    users ||..o{ social_accounts : "소셜 연동"
    users ||..o{ refresh_tokens : "로그인 유지"
    users ||--o| user_weights : "내 가중치"
    users ||--o{ saved_locations : "위치 저장"
    users ||--o{ saved_regions : "지역 저장"
    regions ||--o{ saved_regions : "저장 대상"
    regions |o..o{ infra_facilities : "소속 행정동"
    regions ||--o{ region_infra_stats : "동별 집계"
    infra_categories ||--o{ region_infra_stats : "카테고리별 집계"
    infra_categories ||..o{ infra_facilities : "시설 분류"
    regions ||..o{ compare_report_cache : "비교 지역 A"
    regions ||..o{ compare_report_cache : "비교 지역 B"
    data_versions ||..o{ compare_report_cache : "생성 기준 버전"
    sidos ||..o{ sigungus : "소속 시도"
    sigungus ||..o{ regions : "소속 시군구"
    users ||..o{ posts : "글 작성"
    sidos |o..o{ posts : "게시 지역(시도)"
    sigungus |o..o{ posts : "게시 지역(시군구)"
    regions |o..o{ posts : "게시 지역(동)"
    posts ||..o{ comments : "댓글"
    users ||..o{ comments : "댓글 작성"
    comments |o..o{ comments : "대댓글"

    users {
        bigint id PK
        varchar login_id UK "일반가입 ID, 소셜 전용은 NULL"
        varchar password_hash "소셜 전용은 NULL"
        varchar email
        varchar nickname UK "게시판 작성자 표시명, 탈퇴 회원 제외하고 중복 불가"
        varchar role "USER / ADMIN"
        timestamptz created_at
        timestamptz deleted_at "탈퇴(소프트 삭제)"
    }
    social_accounts {
        bigint id PK
        bigint user_id FK
        varchar provider "GOOGLE / NAVER / KAKAO"
        varchar provider_user_id "UK(provider, provider_user_id)"
        timestamptz linked_at
    }
    refresh_tokens {
        bigint id PK
        bigint user_id FK
        varchar token_hash UK "토큰 원문 대신 SHA-256 해시만 저장"
        timestamptz expires_at "만료 시각"
        timestamptz created_at
    }
    user_weights {
        bigint user_id PK, FK
        smallint w_convenience "1하 2중 3상"
        smallint w_bus_stop
        smallint w_hospital
        smallint w_park
        smallint w_restaurant
        smallint w_safety "안전수준"
        timestamptz updated_at
    }
    sidos {
        char sido_code PK "시도코드 2자리"
        varchar name
        boolean is_active
    }
    sigungus {
        char sigungu_code PK "시군구코드 5자리"
        char sido_code FK
        varchar name
        boolean is_active
    }
    regions {
        char adm_code PK "행정동코드 10자리"
        char sigungu_code FK "adm_code 앞 5자리"
        varchar dong_name
        geometry boundary "MultiPolygon, GIST"
        geometry boundary_display "단순화한 표시용 경계"
        geometry center_point "Point"
        numeric area_km2 "밀도 계산 시 사용"
        boolean is_active "통폐합 시 false"
    }
    infra_categories {
        varchar code PK
        varchar name
        varchar icon
        boolean is_filter_visible "지도 필터 노출 여부, CCTV만 false"
    }
    infra_facilities {
        bigint id PK
        varchar category_code FK
        varchar name
        varchar address
        geometry location "Point, GIST"
        char adm_code FK "적재 시 좌표로 계산, NULL 가능"
        varchar source "출처 데이터셋 코드"
        varchar source_id "출처 안에서의 고유 ID, UK(source, source_id)"
    }
    region_infra_stats {
        char adm_code PK, FK
        varchar category_code PK, FK
        int facility_count "표시용 개수"
        numeric density_per_km2 "순위용 밀도"
    }
    data_versions {
        int id PK "가장 큰 id = 현재 버전"
        date stats_base_date "공공데이터 기준일"
        date boundary_base_date "행정동 경계 기준일"
        timestamptz loaded_at "적재 완료 시각"
    }
    saved_locations {
        bigint user_id PK, FK
        bigint id PK
        varchar alias "자취방 후보 1"
        geometry location "Point"
        timestamptz created_at
    }
    saved_regions {
        bigint user_id PK, FK
        char adm_code PK, FK "UK(user_id, adm_code)"
        bigint id PK
        timestamptz created_at
    }
    compare_report_cache {
        bigint id PK
        char adm_code_a FK "항상 a < b"
        char adm_code_b FK
        int version_id FK "UK(a, b, version_id)"
        text report
        timestamptz created_at "30일 지나면 삭제"
    }
    posts {
        bigint id PK
        bigint user_id FK
        varchar category "말머리 6종"
        char sido_code FK "지역 선택 안 하면 NULL"
        char sigungu_code FK "시도까지만 고르면 NULL"
        char adm_code FK "시군구까지만 고르면 NULL"
        varchar title "최대 100자"
        text content "에디터 HTML"
        boolean is_notice "공지"
        int view_count
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at "소프트 삭제"
    }
    comments {
        bigint id PK
        bigint post_id FK
        bigint user_id FK
        bigint parent_id FK "대댓글이면 부모 댓글"
        varchar content "최대 500자"
        timestamptz created_at
        timestamptz updated_at
        timestamptz deleted_at "소프트 삭제"
    }
```