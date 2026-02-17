package com.vishal.gatewayserver.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;

@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

//	@ExceptionHandler(NoResourceFoundException.class)
//	public ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException exception, ServerWebExchange exchange) {
//		String path = exchange.getRequest().getPath().value();
//		log.info("{}", exception.getMessage());
//		ErrorResponseDto errorResponseDTO = new ErrorResponseDto(path, HttpStatus.NOT_FOUND, "The requested resource does not exist",
//				LocalDateTime.now());
//		return new ResponseEntity<>(errorResponseDTO, HttpStatus.NOT_FOUND);
//	}
}
