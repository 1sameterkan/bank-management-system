package com.samet.bankmanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.AccountStatus;
import com.samet.bankmanagement.entity.Customer;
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
	}
	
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
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
}
