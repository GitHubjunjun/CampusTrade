package com.campus.trade.exception;

/** 业务异常基类：Service 层抛出，UI 层捕获转友好提示 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
    public BusinessException(String message, Throwable cause) { super(message, cause); }
}
