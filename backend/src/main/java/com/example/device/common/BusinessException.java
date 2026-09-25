package com.example.device.common;

import lombok.Getter;

/**
 * 业务异常：可携带业务状态码，用于提示性场景（如事件期间人工调整需二次确认）。
 */
@Getter
public class BusinessException extends RuntimeException {

    private final Integer code;

    public BusinessException(String message) {
        super(message);
        this.code = 500;
    }

    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }
}
