package com.samet.bankmanagement.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.AccountStatus;
import com.samet.bankmanagement.entity.Customer;
import com.samet.bankmanagement.exception.BusinessRuleException;
import com.samet.bankmanagement.exception.ResourceNotFoundException;
import com.samet.bankmanagement.repository.AccountRepository;
import com.samet.bankmanagement.repository.CustomerRepository;

@Service
public class AccountService {

	private final AccountRepository accountRepository; // Hesapları veritabanına kaydetmek ve sorgulamak için.
	private final CustomerRepository customerRepository; // Hesap açılacak müşteriyi bulmak için.
	
	// AccountRepository hesap işlemlerini, CustomerRepository ise hesap açılacak müşteriyi bulma işlemlerini yönetir.
	// Spring, bu bağımlılıkları Constructor Injection ile otomatik olarak sağlar.
	public AccountService(AccountRepository accountRepository, CustomerRepository customerRepository) {	// Constructor: Spring, AccountRepository nesnesini otomatik olarak bu sınıfa aktarır.
		this.accountRepository = accountRepository;				   //  Buna Dependency Injection denir.
		this.customerRepository = customerRepository;
	}
	
	private Customer findCustomerById(Long customerId) {
		return customerRepository.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı!"));
	}
	
	// Rastgele ve benzersiz olması amaçlanan bir kimlik üretir.
	private String generateAccountNumber() {
		return UUID.randomUUID().toString();
	}
	
	public Account createAccount(Long customerId, Account account) {
		Customer customer = findCustomerById(customerId);	// Verilen ID'ye sahip müşteriyi buluyoruz. Bulamazsak işlem burada durur.
		
		account.setAccountNumber(generateAccountNumber()); // Hesap numarasını otomatik oluşturuyoruz.
		account.setBalance(BigDecimal.ZERO);	// Başlangıç bakiyesi : 0 TL olarak belirlenir.
		account.setStatus(AccountStatus.ACTIVE);	// Hesap durumu : Yeni açılan hesap aktif olarak başlar.
		
		customer.addAccount(account);	// Hesabı müşteriye bağlıyoruz: Customer sınıfında oluşturduğumuz metot ile 
		 								// hem müşterinin hesap listesine hesabı ekliyoruz hem de hesabın customer alanını ayarlıyoruz.
		
		return accountRepository.save(account); // Veritabanına kaydediyoruz:
	}
	
	// Belirtilen müşteriye ait tüm hesapları getirir.
	public List<Account> getAccountsByCustomerId(Long customerId){
		return accountRepository.findByCustomer_Id(customerId);
	}
	
	// ID üzerinden hesabı bulur, bulunamazsa hata fırlatır.
	public Account getAccountById(Long id) {
	// Çünkü AccountRepository, JpaRepository<Account, Long> sınıfını genişletiyor ve findById() metodunu zaten hazır olarak alıyor.
		return accountRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hesap bulunamadı!"));	
	}
	
	// Hesabı, bankacılık kurallarına uygun şekilde kapatır.
	public Account closeAccount(Long id) {
	    
		// Hesabı ID üzerinden bulur.
		Account account = getAccountById(id);
		
	    // Hesabın aktif olup olmadığını kontrol eder.
		if(account.getStatus() != AccountStatus.ACTIVE) {
			throw new BusinessRuleException("Yalnızca aktif hesaplar kapatılabilir!");
		}
		
	    // Hesap bakiyesinin sıfır olup olmadığını kontrol eder.
		if(account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
			throw new BusinessRuleException("Bakiyesi sıfır olmayan hesaplar kapatılamaz!");
		}
		
	    // Hesabın durumunu CLOSED olarak günceller.
		account.setStatus(AccountStatus.CLOSED);
		
	    // Güncellenen hesabı veritabanına kaydeder.
		return accountRepository.save(account);
	}
	
	
/*
Controller --> HTTP isteklerini karşılar
Service    --> Hesap açma kurallarını uygular
Repository --> Veritabanı işlemlerini yapar
Entity     --> Hesap verisini temsil eder
*/	
}
