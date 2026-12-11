package com.jiyun.common.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.jiyun.common.model.Result;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 全局统一异常处理器（由 jiyun-common 自动装配，各服务不再重复定义）
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public Result<Void> handleValidException(MethodArgumentNotValidException e) {
		String msg = e.getBindingResult().getFieldErrors().stream()
				.findFirst() //取得是错误消息列表的第一个（比如用户名和手机号都有重复，只会提示 "用户名已被注册"）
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
	
	@ExceptionHandler(NotLoginException.class)
	public Result<Void> handleNotLoginException(NotLoginException exception) {
		return Result.reLogin("未登录或登录已过期，请重新登录");
	}
	
	@ExceptionHandler(ReLoginException.class)
	public Result<Void> handleReLoginException(ReLoginException exception) {
		return Result.reLogin(exception.getMessage());
	}
	
	@ExceptionHandler({NotRoleException.class, NotPermissionException.class})
	public Result<Void> handleNoPermissionException(Exception exception) {
		if (exception instanceof NotRoleException notRole) {
			return Result.forbidden("无权限：需要角色 " + notRole.getRole());
		}
		if (exception instanceof NotPermissionException notPermission) {
			return Result.forbidden("无权限：需要权限 " + notPermission.getPermission());
		}
		return Result.forbidden("无权限");
	}
	
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public Result<Void> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception) {
		return Result.fail("上传文件过大，请压缩后重试");
	}
	
	@ExceptionHandler(Exception.class)
	public Result<Void> handleException(Exception exception) {
		log.error("系统异常", exception);
		return Result.fail("系统异常，请联系管理员");
	}
}
