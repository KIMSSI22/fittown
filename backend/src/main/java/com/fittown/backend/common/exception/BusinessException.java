package com.fittown.backend.common.exception;

public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    // 기본 메시지를 쓸 때
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    // 상황에 맞는 메시지로 바꿀 때
    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}