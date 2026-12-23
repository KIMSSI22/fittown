package com.fittown.backend.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    // 400: 요청이 잘못됨
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값이 올바르지 않습니다"),
    // 401: 로그인 안 함
    LOGIN_REQUIRED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다"),
    // 401: 로그인 실패 (아이디 또는 비밀번호가 틀림). 어느 쪽이 틀렸는지는 알려 주지 않는다
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 올바르지 않습니다"),
    // 403: 로그인은 했지만 권한 없음 (예: 남의 게시글 삭제)
    FORBIDDEN(HttpStatus.FORBIDDEN, "권한이 없습니다"),
    // 404: 대상 없음
    NOT_FOUND(HttpStatus.NOT_FOUND, "대상을 찾을 수 없습니다"),
    // 405: 지원하지 않는 메서드 (예: GET만 되는 주소에 POST)
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다"),
    // 409: 중복 (예: 아이디, 닉네임, 이미 저장한 지역)
    DUPLICATE(HttpStatus.CONFLICT, "이미 존재합니다"),
    // 429: 하루 사용 횟수 초과 (예: AI)
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "사용 횟수를 모두 썼습니다"),
    // 502: 외부 API(TMAP, LLM, 카카오) 실패
    EXTERNAL_API_ERROR(HttpStatus.BAD_GATEWAY, "외부 서비스 호출에 실패했습니다"),
    // 500: 예상하지 못한 서버 오류
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}