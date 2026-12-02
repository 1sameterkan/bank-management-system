package com.samet.bankmanagement.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.samet.bankmanagement.dto.TransactionResponse;
import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.Transaction;
import com.samet.bankmanagement.entity.TransactionType;
import com.samet.bankmanagement.exception.ResourceNotFoundException;
import com.samet.bankmanagement.repository.AccountRepository;
import com.samet.bankmanagement.repository.TransactionRepository;

//Finansal işlem geçmişinin yönetiminden sorumludur.
@Service
public class TransactionService {

	// İşlem kayıtlarını kaydetmek ve sorgulamak için.
	private final TransactionRepository transactionRepository;
	
	// İşlem geçmişi sorgulanacak hesabın varlığını kontrol etmek için.
	private final AccountRepository accountRepository;
    
	// Constructor Injection
	public TransactionService(TransactionRepository transactionRepository, AccountRepository accountRepository) {
		this.transactionRepository = transactionRepository;
		this.accountRepository = accountRepository;
	}

// Gerçekleştirilen finansal işlemin geçmiş kaydını oluşturur.
	// İşlem kaydının mevcut bir transaction kapsamında oluşturulmasını zorunlu kılar. Eğer yoksa hata fırlatır.
	@Transactional(propagation = Propagation.MANDATORY)
	public void createTransaction(Account account, TransactionType type, BigDecimal amount, BigDecimal balanceBefore, BigDecimal balanceAfter, String referenceNumber) {
		
		Transaction transaction = new Transaction();
		
		transaction.setAccount(account);
		transaction.setType(type);
		transaction.setAmount(amount);
		transaction.setBalanceBefore(balanceBefore);
		transaction.setBalanceAfter(balanceAfter);
		transaction.setCurrency(account.getCurrency());
		transaction.setCreatedAt(LocalDateTime.now());
		transaction.setReferenceNumber(referenceNumber);
		
		transactionRepository.save(transaction);
	}
	
// Belirli bir hesaba ait işlem geçmişini en yeniden en eskiye doğru getirir.
	@Transactional(readOnly = true)		// Bu metotta veritabanına kayıt eklemiyoruz, silmiyoruz veya güncellemiyoruz. Sadece veri okuyoruz.
	public List<TransactionResponse> getTransactionsByAccountId(Long accountId){
		
	    // İşlem geçmişi sorgulanacak hesabın varlığını kontrol eder.
		if(!accountRepository.existsById(accountId)) {
			throw new ResourceNotFoundException("Hesap bulunamadı!");
		}
		
	    // Hesaba ait işlem kayıtlarını getirir.
		List<Transaction> transactions = transactionRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
		
	    // Transaction entity nesnelerini Response DTO nesnelerine dönüştürür.
		return transactions.stream().map(TransactionResponse::new).toList();
	}
	
				/*
				stream() --> Liste üzerinde işlem yapmamızı sağlar.
				map(TransactionResponse::new) --> Her Entity nesnesini DTO nesnesine dönüştürür.
				toList() --> DTO nesnelerini liste olarak toplar.
			 	*/
	
// Aynı referans numarasına sahip finansal işlem kayıtlarını getirir.
	// İşlem geçmişinin sorgulanmasını ve DTO dönüşümünü okuma amaçlı tek bir transaction kapsamında gerçekleştirir.
	@Transactional(readOnly = true)
	public List<TransactionResponse> getTransactionsByReferenceNumber(String referenceNumber){
		
	    // Referans numarasına ait işlem kayıtlarını getirir.
		List<Transaction> transactions = transactionRepository.findByReferenceNumber(referenceNumber);
		
	    // Referans numarasına ait herhangi bir işlem bulunamadıysa hata fırlatır.
		if(transactions.isEmpty()) {
			throw new ResourceNotFoundException("İşlem bulunamadı!");
		}
		
	    // Transaction entity nesnelerini Response DTO nesnelerine dönüştürür.
		return transactions.stream().map(TransactionResponse::new).toList();
	}

}
