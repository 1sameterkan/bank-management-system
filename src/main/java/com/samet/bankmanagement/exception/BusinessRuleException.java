package com.samet.bankmanagement.exception;

public class BusinessRuleException extends RuntimeException{

	// İş kurallarına aykırı işlemlerde fırlatılan özel hata sınıfıdır.
	public BusinessRuleException(String message) {
		super(message);
	}
}
