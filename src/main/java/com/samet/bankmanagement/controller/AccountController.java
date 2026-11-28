package com.samet.bankmanagement.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.samet.bankmanagement.dto.AccountResponse;
import com.samet.bankmanagement.dto.CreateAccountRequest;
import com.samet.bankmanagement.dto.TransferRequest;
import com.samet.bankmanagement.dto.AmountRequest;
import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.service.AccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

	// Hesap işlemlerini Service katmanına yönlendirebilmek için AccountService nesnesini tutuyoruz.
	private final AccountService accountService;
	
    // Hesap işlemlerini gerçekleştirmek için Service katmanına ihtiyaç duyuyoruz.
	public AccountController (AccountService accountService) {	// Constructor Injection : Spring, AccountService nesnesini otomatik olarak constructor üzerinden bize veriyor.
		this.accountService = accountService;
	}
	
/*
@PostMapping --> POST HTTP isteğini karşılar.
@PathVariable --> URL içerisindeki müşteri ID'sini alır.
@RequestBody --> JSON verisini Account nesnesine dönüştürür.
accountService.createAccount() --> İşlemi Service katmanına aktarır.
return --> Oluşturulan hesabı HTTP yanıtı olarak döndürür.
*/	
	
	
//	@PostMapping("/{customerId}")
//	public Account createAccount(@PathVariable Long customerId, @RequestBody Account account) {
//		return accountService.createAccount(customerId, account);
//	}
	// Önceki yöntem: Kullanıcıdan doğrudan Account Entity alıyorduk.
	// Bu durumda kullanıcı hesap numarası, bakiye ve hesap durumu gibi
	// backend tarafından yönetilmesi gereken alanları da gönderebilirdi.
	//
	// Yeni yöntem: CreateAccountRequest DTO kullanarak yalnızca
	// izin verdiğimiz alanları (currency) kullanıcıdan alıyoruz.
	// Böylece hassas alanların kontrolü tamamen backend'de kalıyor.

// Hesap oluştururuz.
	@PostMapping("/{customerId}")
	public AccountResponse createAccount(@PathVariable Long customerId, @Valid @RequestBody CreateAccountRequest createAccountRequest) {
		// Yeni bir Account nesnesi oluşturur.
		Account account = new Account();

		// Kullanıcının gönderdiği para birimini hesaba atar.
		account.setCurrency(createAccountRequest.getCurrency());

		// Hesabı Service katmanına göndererek oluşturur ve kaydeder.
		Account createdAccount = accountService.createAccount(customerId, account);

		// Oluşturulan hesabı API yanıtı için Response DTO'ya dönüştürür.
		return new AccountResponse(createdAccount);
	}
	
// Belirtilen müşterinin tüm hesaplarını listeler.
	@GetMapping("/customer/{customerId}")
	public List<AccountResponse> getAccountsByCustomerId(@PathVariable Long customerId){
		
		List<Account> accounts = accountService.getAccountsByCustomerId(customerId);	// Service katmanından müşteriye ait bütün hesapları alır.
		
		return accounts.stream().map(AccountResponse::new).toList();
		/*
		# accounts.stream() --> Listenin elemanlarını sırayla işleyebilmemizi sağlar.
		
		# .map(AccountResponse::new) --> Listedeki her Account nesnesini bir AccountResponse nesnesine dönüştürür. Böylece Entity yerine DTO döndürürüz
		
		*/
	}
	
// ID üzerinden hesap detaylarını getirir.
	@GetMapping("/{id}")
	public AccountResponse getAccountById(@PathVariable Long id) {
		Account account = accountService.getAccountById(id);
		return new AccountResponse(account);
	}
	
	@PatchMapping("/{id}/close")
	public AccountResponse closeAccount(@PathVariable Long id) {
		Account closedAccount = accountService.closeAccount(id);
		return new AccountResponse(closedAccount);
	}

// Belirtilen hesaba para yatırma isteğini karşılar.
	@PostMapping("/{id}/deposit")
	public AccountResponse deposit(@PathVariable Long id, @Valid @RequestBody AmountRequest request) {
	    
		// Para yatırma işlemini Service katmanına gönderiyoruz.
		Account updateAccount = accountService.deposit(id, request.getAmount());
		
		// Güncellenmiş Entity nesnesini Response DTO'ya dönüştürerek kullanıcıya gönderiyoruz.
		return new AccountResponse(updateAccount);
	}

// Belirtilen hesaptan para çekme isteğini karşılar.
	@PostMapping("/{id}/withdraw")
	public AccountResponse withdraw(@PathVariable Long id, @Valid @RequestBody AmountRequest request) {
		
	    // Para çekme işlemini Service katmanına gönderiyoruz.
		Account updateAccount = accountService.withdraw(id, request.getAmount());
	    
		// Güncellenen hesabı Response DTO olarak döndürüyoruz.
		return new AccountResponse(updateAccount);
	}
	
// İki farklı banka hesabı arasında para transferi isteğini karşılar.
	@PostMapping("/transfer")
	public ResponseEntity<Void> transfer(@Valid @RequestBody TransferRequest request){
// ResponseEntity, HTTP yanıtının durum kodunu, başlıklarını (headers) ve gövdesini (body) yönetmemizi sağlayan Spring sınıfı.

	    // Transfer işlemini Service katmanına gönderiyoruz.
		accountService.transfer(request.getFromAccountId(), request.getToAccountId(), request.getAmount());
		
	    // İşlem başarılıysa gövdesiz 204 No Content yanıtı döndürüyoruz.
		return ResponseEntity.noContent().build();
// transfer sonucunda herhangi bir hesap bilgisi döndürmüyoruz. İşlemin başarılı olduğunu HTTP durum koduyla bildiriyoruz.
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}