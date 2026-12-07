package com.jiyun.admin.common;

import com.jiyun.common.exception.ServiceException;
import com.jiyun.common.model.Result;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public Result<Void> handleValidException(MethodArgumentNotValidException e) {
		String msg = e.getBindingResult().getFieldErrors().stream()
				.findFirst() //取得是错误消息列表的第一个（比如用户名和手机号都有重复，只会提示 “用户名已被注册”）
				.map(FieldError::getDefaultMessage)
				.orElse("参数校验失败");
		
		return Result.fail(msg);
	}
	
	@ExceptionHandler(ConstraintViolationException.class)
	public Result<Void> handleConstraintViolationException(ConstraintViolationException e) {
		String msg = e.getConstraintViolations().stream()
				.findFirst()
				.map(ConstraintViolation::getMessage)
				.orElse("参数校验失败");
		
		return Result.fail(msg);
	}
	
	@ExceptionHandler(ServiceException.class)
	public Result<Void> handleServiceException(Exception exception) {
		return Result.fail(exception.getMessage());
	}
	
	@ExceptionHandler(Exception.class)
	public Result<Void> handleException(Exception exception) {
		log.error("系统异常", exception);
		return Result.fail("系统异常，请联系管理员");
	}
}
