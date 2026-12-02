package com.samet.bankmanagement.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.AccountStatus;
import com.samet.bankmanagement.entity.Customer;
import com.samet.bankmanagement.entity.TransactionType;
import com.samet.bankmanagement.exception.BusinessRuleException;
import com.samet.bankmanagement.exception.ResourceNotFoundException;
import com.samet.bankmanagement.repository.AccountRepository;
import com.samet.bankmanagement.repository.CustomerRepository;

/*
Controller --> HTTP isteklerini karşılar
Service    --> Hesap açma kurallarını uygular
Repository --> Veritabanı işlemlerini yapar
Entity     --> Hesap verisini temsil eder
*/	

@Service
public class AccountService {

	// Maksimum parasal değer
	private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999999999999.99");
	// static --> Nesneye değil, sınıfa aittir.
	
	private final AccountRepository accountRepository; // Hesapları veritabanına kaydetmek ve sorgulamak için.
	private final CustomerRepository customerRepository; // Hesap açılacak müşteriyi bulmak için.
	private final TransactionService transactionService;	// Finansal işlemlerin geçmiş kayıtlarını oluşturmak için.
	
	// AccountRepository hesap işlemlerini, CustomerRepository ise hesap açılacak müşteriyi bulma işlemlerini yönetir.
	// Spring, bu bağımlılıkları Constructor Injection ile otomatik olarak sağlar.
	public AccountService(AccountRepository accountRepository, CustomerRepository customerRepository, TransactionService transactionService) {	// Constructor: Spring, AccountRepository nesnesini otomatik olarak bu sınıfa aktarır.
		this.accountRepository = accountRepository;				   //  Buna Dependency Injection denir.
		this.customerRepository = customerRepository;
		this.transactionService = transactionService;
	}
	
	private Customer findCustomerById(Long customerId) {
		return customerRepository.findById(customerId).orElseThrow(() -> new ResourceNotFoundException("Müşteri bulunamadı!"));
	}
	
	// Rastgele ve benzersiz olması amaçlanan bir kimlik üretir.
	private String generateAccountNumber() {
		return UUID.randomUUID().toString();
	}
	
	// Müşteri sorgulama, hesap ilişkilendirme ve kaydetme işlemlerinin tek bir transaction kapsamında gerçekleşmesini sağlar.
	@Transactional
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
	@Transactional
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

//#################################################################################################
// Finansal işlemlerde kullanılacak para tutarının
// bankacılık kurallarına uygunluğunu kontrol eder.
	private void validateAmount(BigDecimal amount) {
		
		// Önce null kontrolü yapılır. Böylece null bir nesne üzerinden
		// compareTo() çağrılarak NullPointerException oluşması engellenir.
		// Tutarın null, sıfır veya negatif olmasını engeller.
	    if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
	        throw new BusinessRuleException("Tutar sıfırdan büyük olmalıdır!");
	    }

	    // Ondalık basamak sayısını ve maksimum tutarı kontrol eder.
	    if(amount.scale() > 2 ||amount.compareTo(MAX_AMOUNT) > 0) {
	        throw new BusinessRuleException("Geçersiz para tutarı!");
	    }
	}
//#################################################################################################
	
// Aktif bir hesaba geçerli tutarda para yatırılmasını sağlar.
	@Transactional
	public Account deposit(Long id, BigDecimal amount) {
		
		Account account = getAccountById(id);  // Para yatırılacak hesabı bul
		
		if(account.getStatus() != AccountStatus.ACTIVE) {	// Hesap AKTİF mi?
			throw new BusinessRuleException("Yalnızca aktif hesaplara para yatırılabilir!");
		}
		
		validateAmount(amount);
		
		BigDecimal balanceBefore = account.getBalance();	// İşlem öncesindeki hesap bakiyesini saklar.
		
		BigDecimal newBalance = account.getBalance().add(amount);  // Yeni hesap bakiyesini hesaplar. --> Mevcut + Tutar = Yeni Bakiye
		
		if(newBalance.compareTo(MAX_AMOUNT) > 0) {   // Yeni bakiyenin veritabanı sınırını aşmasını engeller.
	        throw new BusinessRuleException("Hesap bakiye sınırı aşılamaz!"); 
		}
		
		account.setBalance(newBalance);
		
		Account savedAccount = accountRepository.save(account);
		
		String referenceNumber = UUID.randomUUID().toString();	 // İşlem için benzersiz referans numarası oluşturur.
		
	    // Para yatırma işleminin geçmiş kaydını oluşturur.
		transactionService.createTransaction(savedAccount, TransactionType.DEPOSIT, amount, balanceBefore, newBalance, referenceNumber);
		
		return savedAccount;
	}

// Aktif bir hesaptan geçerli tutarda para çekilmesini sağlar.
	@Transactional
	public Account withdraw(Long id, BigDecimal amount) {
		
		Account account = getAccountById(id);	// Para çekilecek hesabı buluyoruz.
		
		// Hesap aktif değilse hata mesajı fırlat.
		if(account.getStatus() != AccountStatus.ACTIVE) {	
			throw new BusinessRuleException("Yalnızca aktif hesaplardan para çekilebilir!");
		}
		
		validateAmount(amount);
		
		// Hesapta çekilmek istenen tutar kadar para olup olmadığını kontrol ediyoruz
		if(account.getBalance().compareTo(amount) < 0) {			// Bakiye > tutar --> 1 Döndürür. 
			throw new BusinessRuleException("Yetersiz bakiye!");	// Bakiye = tutar --> 0 Döndürür.
		}															// Bakiye < tutar --> -1 Döndürür.
		
	    // İşlem öncesindeki hesap bakiyesini saklıyoruz.
		BigDecimal balanceBefore = account.getBalance();
		
		BigDecimal newBalance = account.getBalance().subtract(amount);   // Mevcut bakiyeden çekilecek tutarı çıkarıyoruz.
		
		account.setBalance(newBalance);
		
		Account savedAccount = accountRepository.save(account);
		
		String referenceNumber = UUID.randomUUID().toString();
		
		transactionService.createTransaction(savedAccount, TransactionType.WITHDRAW, amount, balanceBefore, newBalance, referenceNumber);
		
		return savedAccount;
	}
	
// 	İki farklı banka hesabı arasında para transferi gerçekleştirir.
	@Transactional  // İki hesabın güncellenmesini tek bir transaction içerisinde yönetir.
	public void transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
		
		// Hesap ID bilgilerinin geçerli olup olmadığını kontrol ediyoruz.
		if(fromAccountId == null || toAccountId == null || fromAccountId <= 0 || toAccountId <= 0) {
			throw new BusinessRuleException("Geçersiz hesap ID!");
		}
		
		// Bir hesabın kendisine para göndermesini engelliyoruz.
		if(fromAccountId.equals(toAccountId)) {
			throw new BusinessRuleException("Aynı hesaba para transferi yapılamaz!");
		}
		
	    // Gönderen hesabı ID üzerinden buluyoruz.
		Account senderAccount = getAccountById(fromAccountId);
		
	    // Alıcı hesabı ID üzerinden buluyoruz.
		Account receiverAccount = getAccountById(toAccountId);
		
		// Gönderen hesabın aktif olup olmadığını kontrol ediyoruz.
		if(senderAccount.getStatus() != AccountStatus.ACTIVE) {
			throw new BusinessRuleException("Gönderen hesap aktif olmalıdır!");
		}
		
		// Alıcı hesabın aktif olup olmadığını kontrol ediyoruz.
		if(receiverAccount.getStatus() != AccountStatus.ACTIVE) {
			throw new BusinessRuleException("Alıcı hesap aktif olmalıdır!");
		}
		
	    // Ortak tutar doğrulama metodunu çağırıyoruz.(Üstte)
		validateAmount(amount);	

		// Farklı para birimlerine sahip hesaplar arasında transferi engelliyoruz.
		if(!senderAccount.getCurrency().equals(receiverAccount.getCurrency())) {
			throw new BusinessRuleException("Farklı para birimleri arasında transfer yapılamaz!");
		}
		
		// Gönderen hesabın transfer için yeterli bakiyeye sahip olduğunu kontrol eder.
		if(senderAccount.getBalance().compareTo(amount) < 0) {
		    throw new BusinessRuleException("Yetersiz bakiye!");
		}
		
	    // Her iki hesabın işlem öncesindeki bakiyelerini saklıyoruz.
		BigDecimal senderBalanceBefore = senderAccount.getBalance();
		BigDecimal receiverBalanceBefore = receiverAccount.getBalance();
		
	    // Hesapların yeni bakiyelerini hesaplıyoruz.
		BigDecimal senderNewBalance = senderBalanceBefore.subtract(amount);
		BigDecimal receiverNewBalance = receiverBalanceBefore.add(amount);
		
		// Alıcı hesabın yeni bakiyesinin veritabanı sınırını aşmasını engeller.
		if(receiverNewBalance.compareTo(MAX_AMOUNT) > 0) {
		    throw new BusinessRuleException("Alıcı hesap bakiye sınırı aşılamaz!");
		}
		
		// Her iki hesabın bakiyesini güncelliyoruz.
		senderAccount.setBalance(senderNewBalance);
		receiverAccount.setBalance(receiverNewBalance);
		
	    // Güncellenen hesapları veritabanına kaydediyoruz.
		accountRepository.save(senderAccount);
		accountRepository.save(receiverAccount);
		
	    // Aynı transfere ait iki işlem kaydı için ortak referans numarası oluşturuyoruz.
		String referenceNumber = UUID.randomUUID().toString();
		
	    // Gönderen hesabın işlem geçmişini oluşturuyoruz.
		transactionService.createTransaction(senderAccount, TransactionType.TRANSFER_OUT, amount, senderBalanceBefore, senderNewBalance, referenceNumber);
		
	    // Alıcı hesabın işlem geçmişini oluşturuyoruz.
		transactionService.createTransaction(receiverAccount, TransactionType.TRANSFER_IN, amount, receiverBalanceBefore, receiverNewBalance, referenceNumber);
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	

}
