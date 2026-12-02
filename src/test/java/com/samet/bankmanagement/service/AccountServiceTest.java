package com.samet.bankmanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.AccountStatus;
import com.samet.bankmanagement.entity.Customer;
import com.samet.bankmanagement.entity.TransactionType;
import com.samet.bankmanagement.exception.BusinessRuleException;
import com.samet.bankmanagement.exception.ResourceNotFoundException;
import com.samet.bankmanagement.repository.AccountRepository;
import com.samet.bankmanagement.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)	  // JUnit ile Mockito'nun birlikte çalışmasını sağlar.
public class AccountServiceTest {
	
	@Mock	// Repository'nin gerçek veritabanına bağlanmayan taklit nesnesini oluşturur.
	private AccountRepository accountRepository;
	
	@Mock
	private CustomerRepository customerRepository;
	
	@Mock
	private TransactionService transactionService;
	
	@InjectMocks	// Oluşturulan Mock nesnelerini test edeceğimiz Service sınıfına enjekte eder.
	private AccountService accountService;

// Test-1 : Başarılı İşlem Senaryosu(Happy Path)
	@Test
	void shouldCreateAccountSuccesfully() {
	    // ARRANGE - Test için gerekli verileri hazırlıyoruz.
		Customer customer = new Customer();
		customer.setId(3L);
		
		Account account = new Account();
		account.setCurrency("TRY");
		
		when(customerRepository.findById(3L)).thenReturn(Optional.of(customer));	// Eğer Service, ID değeri 3 olan müşteriyi ararsa hazırladığımız müşteri nesnesini döndür.
		
		when(accountRepository.save(account)).thenReturn(account);	// Repository'nin kayıt işlemini taklit ediyoruz. save(account) çağrıldığında aynı hesap nesnesini döndürmesini sağlıyoruz.
		
	    // ACT - Test etmek istediğimiz gerçek metodu çalıştırıyoruz.
		Account result = accountService.createAccount(3L, account);
		
	    // ASSERT - Sonucun beklediğimiz kurallara uygunluğunu kontrol ediyoruz.
		assertEquals(BigDecimal.ZERO, result.getBalance());
		assertEquals(AccountStatus.ACTIVE, result.getStatus());
		assertNotNull(result.getAccountNumber());
		assertEquals(customer, result.getCustomer());
		assertEquals("TRY", result.getCurrency());
		
		verify(accountRepository).save(account);
	}
	
// Test-2 : Başarısız İşlem Senaryosu(Negative Path)
// Veritabanında bulunmayan bir müşteri için banka hesabı oluşturulmasını engellediğimizi doğrulamak.
	@Test
	void shouldThrowExceptionWhenCustomerNotFound() {
		
	    // ARRANGE - Test verilerini hazırlıyoruz.
		Account account = new Account();
		account.setCurrency("TRY");
		
		// Repository'ye, 9999 ID'li müşteri arandığında boş sonuç döndürmesini söylüyoruz. Yani müşterinin bulunmadığı durumu taklit ediyoruz.
		when(customerRepository.findById(9999L)).thenReturn(Optional.empty());
		
	    // ACT & ASSERT - Beklenen hatanın fırlatıldığını kontrol ediyoruz.
		ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,() -> accountService.createAccount(9999L, account));
		 
		// Hata mesajının doğruluğunu kontrol ediyoruz.
		assertEquals("Müşteri bulunamadı!", exception.getMessage());
		
	    // Hesabın kaydedilmediğini doğruluyoruz.
		verify(accountRepository, never()).save(any(Account.class));
/*
verify(): Bir metodun çağrılıp çağrılmadığını doğrular.
never(): Metodun hiçbir zaman çağrılmamasını bekler.
any(Account.class): Herhangi bir Account nesnesini temsil eder.	
*/
	}
	
// Repository belirli bir müşteriye ait iki hesap döndürdüğünde Service katmanının bu iki hesabı doğru şekilde döndürdüğünü doğrulamak.
	@Test
	void shouldGetAccountsByCustomerId() {
		
		Account account1 = new 	Account();
		account1.setId(1L);
		account1.setCurrency("TRY");
		
		Account account2 = new 	Account();
		account2.setId(2L);
		account2.setCurrency("USD");
		
		List<Account> accounts = List.of(account1, account2);
		
		when(accountRepository.findByCustomer_Id(3L)).thenReturn(accounts); // Mockito'ya, 3 ID'li müşterinin hesapları sorgulandığında hazırladığımız listeyi döndürmesini söylüyoruz.
		
		List<Account> result = accountService.getAccountsByCustomerId(3L);	 
		
		assertEquals(2, result.size());
		assertEquals(accounts, result);
		
		verify(accountRepository).findByCustomer_Id(3L);
	}
	
// Repository, verilen ID'ye sahip hesabı bulduğunda Service katmanının doğru hesabı döndürdüğünü doğrulamak.
	@Test
	void shouldGetAccountById() {
		Account account = new Account();
		account.setId(1L);
		account.setCurrency("TRY");
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		Account result = accountService.getAccountById(1L);
		
		assertEquals(account, result);
		
		verify(accountRepository).findById(1L);
	}

// Kullanıcı var olmayan bir hesabı sorguladığında AccountService sınıfının ResourceNotFoundException fırlattığını doğrulamak.
	@Test
	void shouldThrowExceptionWhenAccountNotFound() {
		
		when(accountRepository.findById(999L)).thenReturn(Optional.empty()); // Hesabın bulunamadığı durum
		
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> accountService.getAccountById(999L));
		
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		
		verify(accountRepository).findById(999L);
	}

// Aktif ve bakiyesi sıfır olan bir hesabın başarıyla kapatıldığını ve güncellenen hesabın kaydedilmek üzere Repository'ye gönderildiğini doğrulamak.
	@Test
	void shouldCloseAccountSuccessfully() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("0.00"));
		
// "AccountRepository içerisindeki findById metodu 1L parametresiyle çağrılırsa, benim hazırladığım account nesnesini döndür."		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		when(accountRepository.save(account)).thenReturn(account);
		
		Account result = accountService.closeAccount(1L);
		
		assertEquals(AccountStatus.CLOSED, result.getStatus());	  // Hesabın kapatıldığını doğruluyoruz.
		assertEquals(new BigDecimal("0.00"), result.getBalance());    // Bakiyenin değişmediğini doğruluyoruz.
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).save(account);
	}

// Zaten CLOSED durumunda olan bir hesabı tekrar kapatmaya çalıştığımızda, Service katmanının işlemi reddettiğini doğrulamak.
	@Test
	void shouldThrowExceptionWhenAccountAlreadyClosed() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.CLOSED);
		account.setBalance(BigDecimal.ZERO);
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.closeAccount(1L));
		
		assertEquals("Yalnızca aktif hesaplar kapatılabilir!", ex.getMessage());
		assertEquals(AccountStatus.CLOSED, account.getStatus());
		
		verify(accountRepository, never()).save(any(Account.class));
	}

// Zaten BLOCKED durumunda olan bir hesabı tekrar kapatmaya çalıştığımızda, Service katmanının işlemi reddettiğini doğrulamak.
	@Test
	void shouldThrowExceptionWhenAccountBlocked() {
		// Bloke edilmiş bir hesap oluşturuyoruz.
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.BLOCKED);
		account.setBalance(BigDecimal.ZERO);
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.closeAccount(1L));

		assertEquals("Yalnızca aktif hesaplar kapatılabilir!", ex.getMessage());
		assertEquals(AccountStatus.BLOCKED, account.getStatus());

		verify(accountRepository, never()).save(any(Account.class));
	}
	
// Hesap aktif olsa bile içerisinde para bulunuyorsa kapatma işleminin reddedildiğini doğrulamak.
	@Test
	void shouldThrowExceptionWhenAccountBalanceIsNotZero() {
		// Bakiyesi sıfır olmayan aktif bir hesap oluşturuyoruz.
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("500.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.closeAccount(1L));
		
		assertEquals("Bakiyesi sıfır olmayan hesaplar kapatılamaz!", ex.getMessage());
		assertEquals(AccountStatus.ACTIVE, account.getStatus());
		assertEquals(new BigDecimal("500.00"), account.getBalance());
		
		verify(accountRepository, never()).save(any(Account.class));		
	}
	
// Aktif bir hesaba para yatırıldığında bakiyenin doğru şekilde güncellendiğini ve hesabın Repository'ye gönderildiğini test ediyoruz.
	@Test
	void shouldDepositSuccessfully() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));
		
	    // Repository'nin hesabı bulma işlemini taklit ediyoruz.
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
	    // Repository'nin hesabı kaydetme işlemini taklit ediyoruz.
		when(accountRepository.save(account)).thenReturn(account);
		
		// Gerçek para yatırma metodumuzu çalıştırıyoruz.
		Account result = accountService.deposit(1L, new BigDecimal("500.00"));
		
		// Yeni bakiyenin doğru olduğunu kontrol ediyoruz.
		assertEquals(new BigDecimal("1500.00"), result.getBalance());
		
		// Hesabın durumunun değişmediğini doğruluyoruz.
		assertEquals(AccountStatus.ACTIVE, result.getStatus());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).save(account);
	}
	
// Sistemde bulunmayan banka hesabına para yatırılmaya çalışıldığında işlemin reddedildiğini ve 
// Repository katmanında herhangi bir kayıt işleminin yapılmadığını doğrulamak istiyoruz.
	@Test
	void shouldThrowExceptionWhenDepositAccountNotFound() {

		// Hesabın veritabanında bulunmadığı durumu taklit ediyoruz.
		when(accountRepository.findById(999L)).thenReturn(Optional.empty());
		
		// Beklenen exception'ın fırlatıldığını doğruluyoruz.
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> accountService.deposit(999L, new BigDecimal("500.00")));
		// assertThrows(): Çalıştırılan metodun beklenen türde Exception fırlattığını doğrular.
		
	    // Hata mesajının doğruluğunu kontrol ediyoruz.
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		
		verify(accountRepository).findById(999L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}

// Kapalı bir hesaba para yatırılmasının engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAccountClosed() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.CLOSED);
		account.setBalance(BigDecimal.ZERO);
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, new BigDecimal("500.00")));
		
		assertEquals("Yalnızca aktif hesaplara para yatırılabilir!", ex.getMessage());
		assertEquals(AccountStatus.CLOSED, account.getStatus());
		assertEquals(BigDecimal.ZERO, account.getBalance());
		
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);	}
	
// Bloke edilmiş bir hesaba para yatırılmasının engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAccountBlocked() {
		Account account = new Account();
		account.setId(1L);
	    account.setStatus(AccountStatus.BLOCKED);
	    account.setBalance(new BigDecimal("1000.00"));
	    
	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
	    
	    BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, new BigDecimal("500.00")));
	    
	    assertEquals("Yalnızca aktif hesaplara para yatırılabilir!", ex.getMessage());
	    assertEquals(AccountStatus.BLOCKED, account.getStatus());
	    assertEquals(new BigDecimal("1000.00"), account.getBalance());
	    
	    verify(accountRepository, never()).save(any(Account.class));
	    
	    // Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
	
// Negatif tutarda para yatırılmasının engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAmountIsNegative() {
		Account account = new Account();
	    account.setId(1L);
	    account.setStatus(AccountStatus.ACTIVE);
	    account.setBalance(new BigDecimal("1000.00"));
	    
	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
	    
	    BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, new BigDecimal("-500.00")));
	    
	    assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
	    assertEquals(new BigDecimal("1000.00"), account.getBalance());
	    
	    verify(accountRepository, never()).save(any(Account.class));
	    
	    // Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}

// Sıfır tutarda para yatırılmasının engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAmountIsZero() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		// tutar 0 girilirse belirlediğimiz hata mesajını fırlat.
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, BigDecimal.ZERO));	
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository, never()).save(any(Account.class));	
		
		// Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
																		   // .class sınıfın tür bilgisini verir, new ise o sınıftan yeni bir nesne oluşturur.
// Null tutarda para yatırılmasının engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAmountIsNull() {
		Account account = new Account();
		account.setId(1L);
	    account.setStatus(AccountStatus.ACTIVE);
	    account.setBalance(new BigDecimal("1000.00"));
	    
	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
	    
	    BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, null));
	    
	    assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
	    assertEquals(new BigDecimal("1000.00"), account.getBalance());
	    
	    verify(accountRepository, never()).save(any(Account.class));	// // Account.class: Account sınıfının tür bilgisini Mockito'ya iletir.
	    
	    // Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
	
// İkiden fazla ondalık basamak içeren tutarların reddedildiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAmountHasInvalidScale() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, new BigDecimal("500.125")));
		
		assertEquals("Geçersiz para tutarı!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository, never()).save(any(Account.class));	
		
		// Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
	
// Maksimum para tutarını aşan işlemlerin reddedildiğini doğrular.
	@Test
	void shouldThrowExceptionWhenDepositAmountExceedsLimit() {
		Account account = new Account();
	    account.setId(1L);
	    account.setStatus(AccountStatus.ACTIVE);
	    account.setBalance(new BigDecimal("1000.00"));

	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
	    
	    BigDecimal amount = new BigDecimal("100000000000000000.00");

	    BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, amount));
	
	    assertEquals("Geçersiz para tutarı!", ex.getMessage());
	    assertEquals(new BigDecimal("1000.00"), account.getBalance());

	    verify(accountRepository, never()).save(any(Account.class));
	    
	    // Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
	
// Para yatırma sonucunda maksimum hesap bakiyesinin aşılmasını engeller.
	@Test
	void shouldThrowExceptionWhenDepositBalanceExceedsLimit() {
		Account account = new Account();
	    account.setId(1L);
	    account.setStatus(AccountStatus.ACTIVE);
	    account.setBalance(new BigDecimal("99999999999999999.99"));

	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
	    
	    BigDecimal amount = new BigDecimal("1.00");

	    BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.deposit(1L, amount));
	
	    assertEquals("Hesap bakiye sınırı aşılamaz!", ex.getMessage());
	    assertEquals(new BigDecimal("99999999999999999.99"), account.getBalance());

	    verify(accountRepository, never()).save(any(Account.class));
	    
	    // Başarısız işlemde TransactionService'in çağrılmadığını doğrular.
	    verifyNoInteractions(transactionService);
	}
	
// Aktif bir hesaptan başarılı şekilde para çekildiğini doğrular.
	@Test
	void shouldWithdrawSuccessfully() {
	    Account account = new Account();
	    account.setId(1L);
	    account.setStatus(AccountStatus.ACTIVE);
	    account.setBalance(new BigDecimal("1000.00"));

	    when(accountRepository.findById(1L)).thenReturn(Optional.of(account));

	    when(accountRepository.save(account)).thenReturn(account);

	    Account result = accountService.withdraw(1L, new BigDecimal("400.00"));

	    assertEquals(new BigDecimal("600.00"), result.getBalance());
	    assertEquals(AccountStatus.ACTIVE, result.getStatus());

	    verify(accountRepository).findById(1L);
	    verify(accountRepository).save(account);
	}
	
// Yetersiz bakiye durumunda para çekme işleminin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawBalanceIsInsufficient() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("1500.00")));
		
		assertEquals("Yetersiz bakiye!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Hesaptaki paranın tamamının başarıyla çekilebildiğini doğrular.
	@Test
	void shouldWithdrawEntireBalanceSuccessfully() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		when(accountRepository.save(account)).thenReturn(account);
		
		Account result = accountService.withdraw(1L, new BigDecimal("1000.00"));
		
		assertEquals(new BigDecimal("0.00"), result.getBalance());
		assertEquals(AccountStatus.ACTIVE, result.getStatus());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).save(account);
	}
	
// Var olmayan bir hesaptan para çekilmesini engellediğimizi doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAccountNotFound() {
		
// AccountRepository içerisindeki findById() metodu 999 ID'siyle çağrılırsa, hesap bulunamadığını ifade eden boş bir Optional döndür.		
		when(accountRepository.findById(999L)).thenReturn(Optional.empty());
		
// Beklenen Exception türünü belirliyoruz. --> ResourceNotFoundException.class
// Gerçek Service metodunu çalıştırıyoruz. --> () -> accountService.withdraw(...)
// Yakalanan Exception nesnesini saklıyoruz. --> ResourceNotFoundException ex			
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> accountService.withdraw(999L, new BigDecimal("1500.00")));
		
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		
		verify(accountRepository).findById(999L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	    
// when() davranışı hazırlar 
// verify() gerçekleşen davranışı doğrular.
	}
	
// Kapalı hesaptan para çekilmesinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAccountClosed() {
		
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.CLOSED);
		account.setBalance(new BigDecimal("0.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("500.00")));
		
		assertEquals("Yalnızca aktif hesaplardan para çekilebilir!", ex.getMessage());
		assertEquals(new BigDecimal("0.00"), account.getBalance());
		assertEquals(AccountStatus.CLOSED, account.getStatus());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Bloke edilmiş bir hesaptan para çekilmesinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAccountBlocked() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.BLOCKED);
		account.setBalance(new BigDecimal("1000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("500.00")));
		
		assertEquals("Yalnızca aktif hesaplardan para çekilebilir!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		assertEquals(AccountStatus.BLOCKED, account.getStatus());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// Negatif tutarda para çekilmesinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAmountIsNegative() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));

		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("-500.00")));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// Sıfır tutarda para çekilmesinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAmountIsZero() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));

		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("0.00")));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// Null tutarda para çekilmesinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAmountIsNull() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));

		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, null));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// İkiden fazla ondalık basamak içeren para çekme işlemlerinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAmountHasInvalidScale() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));

		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("500.125")));
		
		assertEquals("Geçersiz para tutarı!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Maksimum para tutarını aşan para çekme işlemlerinin engellendiğini doğrular.
	@Test
	void shouldThrowExceptionWhenWithdrawAmountExceedsLimit() {
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setBalance(new BigDecimal("1000.00"));

		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.withdraw(1L, new BigDecimal("100000000000000000.00")));
		
		assertEquals("Geçersiz para tutarı!", ex.getMessage());
		assertEquals(new BigDecimal("1000.00"), account.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız para çekme işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// İki aktif hesap arasında başarılı para transferi yapıldığını doğrular.
	@Test
	void shouldTransferSuccessfully() {
		
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));
		
		accountService.transfer(1L, 2L, new BigDecimal("1000.00"));	//Transfer metodumuz void olduğu için doğrudan çağırıyoruz:
		
		assertEquals(new BigDecimal("4000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("3000.00"), receiverAccount.getBalance());
		
		assertEquals(AccountStatus.ACTIVE, senderAccount.getStatus());
		assertEquals(AccountStatus.ACTIVE, receiverAccount.getStatus());
		
		// Toplam para miktarının korunduğunu doğruluyoruz.
		assertEquals(new BigDecimal("7000.00"), senderAccount.getBalance().add(receiverAccount.getBalance()));
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		
		verify(accountRepository).save(senderAccount);	
		verify(accountRepository).save(receiverAccount);
	}

// Aynı hesaba transfer yapılamayacığını doğrular.
	@Test
	void shouldThrowExceptionWhenTransferringToSameAccount() {
		
		Long accountId = 1L;
		BigDecimal amount = new BigDecimal("1000.00");
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(accountId, accountId, amount));
		
		assertEquals("Aynı hesaba para transferi yapılamaz!", ex.getMessage());
		
		verifyNoInteractions(accountRepository);
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}

// Gönderen hesap null olursa
	@Test
	void shouldThrowExceptionWhenSenderAccountIdIsNull() {

		Long senderAccountId = null;
		Long receiverAccountId = 2L;
		BigDecimal amount = new BigDecimal("200.00");
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(senderAccountId, receiverAccountId, amount));
		
		assertEquals("Geçersiz hesap ID!", ex.getMessage());
		
		verifyNoInteractions(accountRepository);
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Null alıcı ID
	@Test
	void shouldThrowExceptionWhenReceiverAccountIdIsNull() {
		
		Long senderAccountId = 1L;
		Long receiverAccountId = null;
		BigDecimal amount = new BigDecimal("200.00");
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(senderAccountId, receiverAccountId, amount));
		
		assertEquals("Geçersiz hesap ID!", ex.getMessage());
		
		verifyNoInteractions(accountRepository);
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}

// Geçersiz gönderen ID	
	@Test
	void shouldThrowExceptionWhenSenderAccountIdIsInvalid() {

		Long senderAccountId = -1L;
		Long receiverAccountId = 2L;
		BigDecimal amount = new BigDecimal("200.00");
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(senderAccountId, receiverAccountId, amount));
		
		assertEquals("Geçersiz hesap ID!", ex.getMessage());
		
		verifyNoInteractions(accountRepository);
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}

// Geçersiz alıcı ID
	@Test
	void shouldThrowExceptionWhenReceiverAccountIdIsInvalid() {

		Long senderAccountId = 1L;
		Long receiverAccountId = 0L;
		BigDecimal amount = new BigDecimal("200.00");
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(senderAccountId, receiverAccountId, amount));
		
		assertEquals("Geçersiz hesap ID!", ex.getMessage());
		
		verifyNoInteractions(accountRepository);
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Gönderen hesabın bulunamaması
	@Test
	void shouldThrowExceptionWhenSenderAccountNotFound() {
		
		Long senderAccountId = 1L;
		Long receiverAccountId = 2L;
		BigDecimal amount = new BigDecimal("200.00");
		
		when(accountRepository.findById(1L)).thenReturn(Optional.empty());
		
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> accountService.transfer(senderAccountId, receiverAccountId, amount));
		
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		
		verify(accountRepository).findById(senderAccountId);	// Gönderen hesap sorgusu
		verify(accountRepository, never()).findById(receiverAccountId);	  // Alıcı hesaba sorgu yapılmamış olması lazım.
		verify(accountRepository, never()).save(any(Account.class));	// Hiçbir hesap kaydedilmedi
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Alıcı hesabın bulunamaması
	@Test
	void shouldThrowExceptionWhenReceiverAccountNotFound() {

		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setBalance(new BigDecimal("5000.00"));
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		
		Long receiverAccountId = 2L;
		BigDecimal amount = new BigDecimal("200.00");
		
		// 1 ID'li hesap Repository üzerinden sorgulanırsa, daha önce oluşturduğum senderAccount nesnesini Optional içerisinde döndür.
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));	// Gönderen hesabın bulunduğunu simüle ediyoruz.
		
		// Alıcı hesap ID'si Repository üzerinden sorgulanırsa, hesabın bulunamadığını belirtmek için boş bir Optional döndür.
		when(accountRepository.findById(receiverAccountId)).thenReturn(Optional.empty());	// Alıcı hesabın bulunamadığını simüle ediyoruz.
		
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> accountService.transfer(1L, receiverAccountId, amount));
		
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(receiverAccountId);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Gönderen hesap kapalı olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenSenderAccountIsClosed() {

		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.CLOSED);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.00")));
		
		assertEquals("Gönderen hesap aktif olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}

// Alıcı hesap kapalı olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenReceiverAccountIsClosed() {
		
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.CLOSED);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.00")));
		
		assertEquals("Alıcı hesap aktif olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));	
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Gönderen hesap bloke olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenSenderAccountIsBlocked() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.BLOCKED);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.00")));
		
		assertEquals("Gönderen hesap aktif olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// Alıcı hesap bloke olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenReceiverAccountIsBlocked() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.BLOCKED);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.00")));
		
		assertEquals("Alıcı hesap aktif olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}	
	
// Hesapların para birimleri farklı olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenCurrenciesAreDifferent() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("USD");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.00")));
		
		assertEquals("Farklı para birimleri arasında transfer yapılamaz!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Gönderen hesabın bakiyesi yetersiz olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenSenderBalanceIsInsufficient() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("7000.00")));
		
		assertEquals("Yetersiz bakiye!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer tutarı null olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenAmountIsNull() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, null));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer tutarı sıfır olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenAmountIsZero() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, BigDecimal.ZERO));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer tutarı negatif olduğunda transfer metodu exception fırlatmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenAmountIsNegative() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("-1000.00")));
		
		assertEquals("Tutar sıfırdan büyük olmalıdır!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer tutarı ikiden fazla ondalık basamak içerdiğinde exception fırlatılmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenAmountScaleExceedsTwo() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("1000.100000")));
		
		assertEquals("Geçersiz para tutarı!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer tutarı maksimum sınırı aştığında exception fırlatılmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenAmountExceedsMaximumLimit() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("100000000000000000.00")));
		
		assertEquals("Geçersiz para tutarı!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("2000.00"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));
		
		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Transfer sonucunda alıcı hesabın bakiyesi maksimum sınırı aşarsa exception fırlatılmalıdır.
	@Test
	void transfer_ShouldThrowException_WhenReceiverBalanceExceedsMaximumLimit() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("99999999999999999.99"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> accountService.transfer(1L, 2L, new BigDecimal("0.01")));
		
		assertEquals("Alıcı hesap bakiye sınırı aşılamaz!", ex.getMessage());
		assertEquals(new BigDecimal("5000.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("99999999999999999.99"), receiverAccount.getBalance());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository, never()).save(any(Account.class));

		// Başarısız transfer işleminde TransactionService çağrılmamalıdır.
	    verifyNoInteractions(transactionService);
	}
	
// Gönderen hesabın tüm bakiyesi transfer edildiğinde işlem başarılı olmalıdır.
	@Test
	void transfer_ShouldSucceed_WhenAmountEqualsSenderBalance() {
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));		
		
		// Transfer yapılmadan önceki toplam para miktarı
		BigDecimal totalBefore = senderAccount.getBalance().add(receiverAccount.getBalance());
		
		accountService.transfer(1L, 2L, new BigDecimal("5000.00"));
		
		// Transfer yapıldıktan sonra toplam para miktarı
		BigDecimal totalAfter = senderAccount.getBalance().add(receiverAccount.getBalance());
		
		// Toplam para miktarının değişmediğini doğruluyoruz.
		assertEquals(0, totalBefore.compareTo(totalAfter));	 // compareTo metodu totalBefor ile totalAfter eşitse "0" döndürür.
		
		assertEquals(new BigDecimal("0.00"), senderAccount.getBalance());
		assertEquals(new BigDecimal("7000.00"), receiverAccount.getBalance());
		assertEquals(AccountStatus.ACTIVE, senderAccount.getStatus());
		assertEquals(AccountStatus.ACTIVE, receiverAccount.getStatus());
		
		verify(accountRepository).findById(1L);
		verify(accountRepository).findById(2L);
		verify(accountRepository).save(senderAccount);
		verify(accountRepository).save(receiverAccount);
	}
	
// Başarılı para yatırma işleminde doğru işlem kaydının oluşturulmasını doğrular.
	@Test
	void deposit_ShouldCreateTransactionSuccessfully() {
		
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setCurrency("TRY");
		account.setBalance(new BigDecimal("5000.00"));
		
		BigDecimal amount = new BigDecimal("1500.00");
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		when(accountRepository.save(account)).thenReturn(account);
		
		accountService.deposit(1L, amount);
		
	    // TransactionService metodunun doğru parametrelerle çağrıldığını doğruluyoruz.
		verify(transactionService).createTransaction(eq(account), eq(TransactionType.DEPOSIT), eq(amount), 
			eq(new BigDecimal("5000.00")), eq(new BigDecimal("6500.00")), anyString()
		);
		// eq() --> Mockito'ya gönderilen parametrenin belirlediğimiz değere eşit olması gerektiğini söyler.
		// anyString() --> Null olmayan herhangi bir String değerini kabul eden Mockito argument matcher metodudur.
	}
	
// Başarılı para çekme işleminde doğru işlem kaydının oluşturulmasını doğrular.
	@Test
	void withdraw_ShouldCreateTransactionSuccessfully() {
		
		Account account = new Account();
		account.setId(1L);
		account.setStatus(AccountStatus.ACTIVE);
		account.setCurrency("TRY");
		account.setBalance(new BigDecimal("5000.00"));
		
		BigDecimal amount = new BigDecimal("1500.00");
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(account));
		when(accountRepository.save(account)).thenReturn(account);
		
		accountService.withdraw(1L, amount);
		
	    // TransactionService metodunun doğru parametrelerle çağrıldığını doğruluyoruz.
		verify(transactionService).createTransaction(eq(account), eq(TransactionType.WITHDRAW), eq(amount), 
			eq(new BigDecimal("5000.00")), eq(new BigDecimal("3500.00")), anyString()
		);
		
	}
	
// Başarılı para transferinde gönderen ve alıcı için doğru işlem kayıtlarının oluşturulmasını doğrular.
	@Test
	void transfer_ShouldCreateTransactionsSuccessfully() {
		
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setStatus(AccountStatus.ACTIVE);
		senderAccount.setCurrency("TRY");
		senderAccount.setBalance(new BigDecimal("5000.00"));
		
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setStatus(AccountStatus.ACTIVE);
		receiverAccount.setCurrency("TRY");
		receiverAccount.setBalance(new BigDecimal("2000.00"));
		
		BigDecimal amount = new BigDecimal("1000.00");
		
		when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
		when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));
		
		accountService.transfer(senderAccount.getId(), receiverAccount.getId(), amount);
		
		// Gönderen hesabın işlem kaydını doğruluyoruz.
		verify(transactionService).createTransaction(eq(senderAccount), eq(TransactionType.TRANSFER_OUT), eq(amount), 
			eq(new BigDecimal("5000.00")), eq(new BigDecimal("4000.00")), anyString()
		);

		// Alıcı hesabın işlem kaydını doğruluyoruz.		
		verify(transactionService).createTransaction(eq(receiverAccount), eq(TransactionType.TRANSFER_IN), eq(amount), 
			eq(new BigDecimal("2000.00")), eq(new BigDecimal("3000.00")), anyString()
		);
		
	    // Üsttekilerden başka bir işlem kaydı çağrısı yapılmadığını doğruluyoruz.
		verifyNoMoreInteractions(transactionService);
	}
	
// Aynı para transferine ait işlem kayıtlarının ortak referans numarası taşıdığını doğrular.
	@Test
	void transfer_ShouldCreateTransactionsWithSameReferenceNumber() {
		 
		Account senderAccount = new Account();
	    senderAccount.setId(1L);
	    senderAccount.setStatus(AccountStatus.ACTIVE);
	    senderAccount.setCurrency("TRY");
	    senderAccount.setBalance(new BigDecimal("5000.00"));

	    Account receiverAccount = new Account();
	    receiverAccount.setId(2L);
	    receiverAccount.setStatus(AccountStatus.ACTIVE);
	    receiverAccount.setCurrency("TRY");
	    receiverAccount.setBalance(new BigDecimal("2000.00"));
	    
	    BigDecimal amount = new BigDecimal("1000.00");
	    
	    when(accountRepository.findById(1L)).thenReturn(Optional.of(senderAccount));
	    when(accountRepository.findById(2L)).thenReturn(Optional.of(receiverAccount));
	    
	    accountService.transfer(1L, 2L, amount);
	    
	    // Referans numaralarını yakalamak için captor oluşturuyoruz.
	    ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
	    // ArgumentCaptor --> Gönderilen gerçek parametreyi yakalamamızı ve sonradan incelememizi sağlar.
	    
	    // İki işlem kaydına gönderilen referans numaralarını yakalıyoruz.
	    verify(transactionService, times(2)).createTransaction(any(Account.class), any(TransactionType.class), any(BigDecimal.class),
	    	any(BigDecimal.class), any(BigDecimal.class), captor.capture()
	    );
	    // times(2) --> Belirttiğimiz parametrelerle eşleşen metodun tam olarak iki kez çağrıldığını doğrular.
	    // captur.capture() --> createTransaction() metodunun son parametresine gönderilen referans numarasını yakalar.
	    // diğer parametrelerde any() kullandık çünkü önceki testimizde hesapları, işlem türlerini, tutarları ve bakiye bilgilerini zaten doğruladık
	    
	    // Yakalanan referans numaralarını liste olarak alıyoruz
	    List<String> referenceNumbers = captor.getAllValues();
	    // getAllValues() --> Yakalanan bütün referans numaralarını liste olarak döndürür.
	    
	    // Referans numarasının null veya boş olmadığını doğruluyoruz.
	    assertNotNull(referenceNumbers.get(0));
	    assertFalse(referenceNumbers.get(0).isBlank());
	    
	    // İki işlem kaydının aynı referans numarasına sahip olduğunu doğruluyoruz.
	    assertEquals(referenceNumbers.get(0), referenceNumbers.get(1));
	}
	
	
	
	
	
	
	
	

	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}