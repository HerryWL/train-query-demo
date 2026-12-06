package com.train.api.config;

import com.train.common.dto.TrainQueryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 全局异常处理：统一错误响应，不向用户暴露原始异常栈 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public TrainQueryResponse handleBadRequest(IllegalArgumentException e) {
        return TrainQueryResponse.fail(400, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public TrainQueryResponse handleUnexpected(Exception e) {
        log.error("未处理异常", e);
        return TrainQueryResponse.fail(500, "系统繁忙，请稍后再试");
    }
}
