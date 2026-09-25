package com.example.device.common;

/**
 * 业务规则异常：启用/回切条件不满足、并发冲突等情况抛出，
 * 由全局异常处理转换为接口错误信息，事务随之整体回滚。
 */
public class BizException extends RuntimeException {

    public BizException(String message) {
        super(message);
    }
}
