package com.fittown.backend.ai.dto;

/**
 * 6개 항목 중요도. 값은 1(하), 2(중), 3(상). user_weights 테이블과 같은 항목
 */
public record Weights(int convenience, int busStop, int hospital, int park, int restaurant, int safety) {}