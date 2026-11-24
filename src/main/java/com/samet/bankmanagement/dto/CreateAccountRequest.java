package com.samet.bankmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/*
Neden ayrı paket?
Entity paketimiz veritabanı modellerini, DTO paketimiz ise API üzerinden aldığımız ve gönderdiğimiz verileri temsil edecek. 
Böylece sorumlulukları birbirinden ayıracağız.
*/
public class CreateAccountRequest {

	@NotBlank(message = "Para birimi boş bırakılamaz!")
	@Pattern( regexp = "TRY|USD|EUR", message = "Para birimi TRY, USD veya EUR olmalıdır.")
	private String currency;
	
	// constructor
	public CreateAccountRequest() {
		
	}
	
	// getter & setter
	public String getCurrency() {
		return this.currency;
	}
	public void setCurrency(String currency) {
		this.currency = currency;
	}
	
/*
Neden yalnızca currency var?
Çünkü hesap açarken kullanıcıdan yalnızca para birimini istiyoruz. 	
*/
}
