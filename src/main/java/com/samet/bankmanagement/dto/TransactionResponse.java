package com.samet.bankmanagement.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.samet.bankmanagement.entity.Transaction;
import com.samet.bankmanagement.entity.TransactionType;

// İşlem geçmişinde kullanıcıya döndürülecek verileri belirler.
public class TransactionResponse {

	private Long id;
	private Long accountId;
	private TransactionType type;
	private BigDecimal amount;
	private BigDecimal balanceBefore;
	private BigDecimal balanceAfter;
	private String currency;
	private LocalDateTime createdAt;
	private String referenceNumber;

// Constructor 
	public TransactionResponse(Transaction transaction) {
		this.id = transaction.getId();
		this.accountId = transaction.getAccount().getId();
		this.type = transaction.getType();
		this.amount = transaction.getAmount();
		this.balanceBefore = transaction.getBalanceBefore();
	    this.balanceAfter = transaction.getBalanceAfter();
	    this.currency = transaction.getCurrency();
	    this.createdAt = transaction.getCreatedAt();
	    this.referenceNumber = transaction.getReferenceNumber();
	}

// Getter Metodları
	public Long getId() {
		return id;
	}

	public Long getAccountId() {
		return accountId;
	}

	public TransactionType getType() {
		return type;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public BigDecimal getBalanceBefore() {
		return balanceBefore;
	}

	public BigDecimal getBalanceAfter() {
		return balanceAfter;
	}

	public String getCurrency() {
		return currency;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public String getReferenceNumber() {
		return referenceNumber;
	}
	
	
	
}