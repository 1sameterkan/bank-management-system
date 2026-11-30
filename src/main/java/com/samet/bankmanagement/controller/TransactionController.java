package com.samet.bankmanagement.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.samet.bankmanagement.dto.TransactionResponse;
import com.samet.bankmanagement.service.TransactionService;

// Finansal işlem geçmişine ait HTTP isteklerini karşılar.
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
	
    // İşlem geçmişi sorgulama işlemlerini gerçekleştirmek için.
	private final TransactionService transactionService;
	
    // Constructor Injection
	public TransactionController(TransactionService transactionService) {
		this.transactionService = transactionService;
	}

// Belirli bir hesaba ait işlem geçmişini getirir.
	@GetMapping("/account/{accountId}")
	public List<TransactionResponse> getTransactionsByAccountId(@PathVariable Long accountId){
		return transactionService.getTransactionsByAccountId(accountId);
	}

// Aynı referans numarasına sahip finansal işlem kayıtlarını getirir.
	@GetMapping("/reference/{referenceNumber}")
	public List<TransactionResponse> getTransactionsByReferenceNumber(@PathVariable String referenceNumber){
		return transactionService.getTransactionalsByReferenceNumber(referenceNumber);
	}
	
}
