package com.samet.bankmanagement.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Kullanıcıdan sadece para yatırmak için gerekli olan tutarı almak ve gelen verinin geçerliliğini kontrol etmek için.
// Para yatırma isteğinde gönderilecek veriyi temsil eder.
public class DepositRequest {

	@NotNull(message = "Tutar boş bırakılamaz!")	// Tutarın null olmasını engeller.
	@Positive(message = "Tutar sıfırdan büyük olmalıdır!")	// Tutarın sıfırdan büyük olmasını sağlar.
	@Digits(integer = 17, fraction = 2, message = "Tutar en fazla 17 tam ve 2 ondalık basamk içermelidir!")
	private BigDecimal amount;
	
	public DepositRequest() {
		
	}
	
	public BigDecimal getAmount() {
		return amount;
	}
	
	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
}
