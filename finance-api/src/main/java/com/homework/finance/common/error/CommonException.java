package com.homework.finance.common.error;

import org.springframework.http.HttpStatus;

// Чтобы не делать много доменных исключений
public class CommonException extends RuntimeException {

    private final HttpStatus status;

    public CommonException(HttpStatus status) {
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
