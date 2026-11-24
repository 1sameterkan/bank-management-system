package com.samet.bankmanagement.dto;

import java.math.BigDecimal;

import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.AccountStatus;

public class AccountResponse {

	private Long id;
	private String accountNumber;
	private BigDecimal balance;
	private String currency;
	private AccountStatus status;
	private Long customerId;
	
	// DTO, Entity yapısını doğrudan dışarı açmadan API üzerinden taşınacak verileri kontrol etmemizi sağlar.
    // Account Entity içerisindeki bilgileri Response DTO'ya aktarır.
	public AccountResponse(Account account) {
		this.id = account.getId();
		this.accountNumber = account.getAccountNumber();
		this.balance = account.getBalance();
		this.currency = account.getCurrency();
		this.status = account.getStatus();
		this.customerId = account.getCustomer().getId();
	}

	public Long getId() {
		return id;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public BigDecimal getBalance() {
		return balance;
	}

	public String getCurrency() {
		return currency;
	}

	public AccountStatus getStatus() {
		return status;
	}

	public Long getCustomerId() {
		return customerId;
	}
	
	
	
}
