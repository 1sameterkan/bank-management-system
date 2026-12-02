package com.samet.bankmanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.samet.bankmanagement.dto.TransactionResponse;
import com.samet.bankmanagement.entity.Account;
import com.samet.bankmanagement.entity.Transaction;
import com.samet.bankmanagement.entity.TransactionType;
import com.samet.bankmanagement.exception.ResourceNotFoundException;
import com.samet.bankmanagement.repository.AccountRepository;
import com.samet.bankmanagement.repository.TransactionRepository;

//TransactionService sınıfının iş mantığını bağımsız olarak test eder.
@ExtendWith(MockitoExtension.class)
public class TransactionServiceTest {
	
	@Mock
	private TransactionRepository transactionRepository;
	
	@Mock
	private AccountRepository accountRepository;

// @Mock: Test ettiğimiz sınıfın bağımlılıklarını taklit eder.
// @InjectMocks: Test edilecek gerçek sınıfı oluşturur ve sahte bağımlılıkları ona aktarır.
	
	@InjectMocks
	private TransactionService transactionService;
	
	
	
// Para yatırma işleminin geçmiş kaydı doğru şekilde oluşturulmalıdır.
	@Test
	void createTransaction_ShouldSaveDepositTransactionSuccessfully() {
		
		Account account = new Account();
		account.setId(1L);
		account.setCurrency("TRY");
		
		transactionService.createTransaction(account, TransactionType.DEPOSIT, new BigDecimal("1500.00"), 
				new BigDecimal("5000.00"), new BigDecimal("6500.00"), "test-reference-001"
		);
		
// Buradaki transaction nesnesi metodun içerisinde oluşturulan yerel bir değişken olduğu için test sınıfımızdan doğrudan erişemiyoruz.
// Ayrıca metodumuz void olduğu için oluşturduğu nesneyi bize döndürmüyor.
// Bu nedenle ArgumentCaptor kullanarak transactionRepository.save() metoduna gönderilen nesneyi yakalıyor ve içerisindeki değerlerin doğru olup olmadığını test ediyoruz.		

		// Repository'ye gönderilen Transaction nesnesini yakalamak için.
		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		
	    // save() metodunun çağrıldığını doğrular ve gönderilen nesneyi yakalar.
		verify(transactionRepository).save(captor.capture());
		
	    // Yakalanan Transaction nesnesini alır bu sayede getter metodlarımızı kullanabiliyoruz.
		Transaction savedTransaction = captor.getValue();
		
	    // İşlem kaydındaki bilgilerin doğru olduğunu kontrol ediyoruz.
		assertEquals(account, savedTransaction.getAccount());
		assertEquals(TransactionType.DEPOSIT, savedTransaction.getType());
		assertEquals(new BigDecimal("1500.00"), savedTransaction.getAmount());
		assertEquals(new BigDecimal("5000.00"), savedTransaction.getBalanceBefore());
		assertEquals(new BigDecimal("6500.00"), savedTransaction.getBalanceAfter());
		assertEquals("TRY", savedTransaction.getCurrency());
		assertEquals("test-reference-001", savedTransaction.getReferenceNumber());
		
		// createdAt alanının null olmadığını kontrol ediyoruz. 
		assertNotNull(savedTransaction.getCreatedAt());		
		
/*
 Hiç when() yazmadık çünkü mevcut createTransaction() metodumuz void ve transactionRepository.save() metodunun döndürdüğü değeri kullanmıyor.
 Bizim için önemli olan Repository'nin ne döndürdüğü değil, Repository'ye hangi nesnenin gönderildiği.	
*/		
	}
	
// Para çekme işleminin geçmiş kaydı doğru şekilde oluşturulmalıdır.
	@Test
	void createTransaction_ShouldSaveWithdrawTransactionSuccessfully() {
		
		Account account = new Account();
		account.setId(1L);
		account.setCurrency("TRY");
		
		transactionService.createTransaction(account, TransactionType.WITHDRAW, new BigDecimal("1500.00"), 
				new BigDecimal("5000.00"), new BigDecimal("3500.00"), "test-reference-002"
		);
		
		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionRepository).save(captor.capture());
		Transaction savedTransaction = captor.getValue();
		
		assertEquals(account, savedTransaction.getAccount());
		assertEquals(TransactionType.WITHDRAW, savedTransaction.getType());
		assertEquals(new BigDecimal("1500.00"), savedTransaction.getAmount());
		assertEquals(new BigDecimal("5000.00"), savedTransaction.getBalanceBefore());
		assertEquals(new BigDecimal("3500.00"), savedTransaction.getBalanceAfter());
		assertEquals("TRY", savedTransaction.getCurrency());
		assertEquals("test-reference-002", savedTransaction.getReferenceNumber());

		assertNotNull(savedTransaction.getCreatedAt());
	
	}

// Giden para transferinin geçmiş kaydı doğru şekilde oluşturulmalıdır.
	@Test
	void createTransaction_ShouldSaveTransferOutTransactionSuccessfully() {
		
		Account account = new Account();
		account.setId(1L);
		account.setCurrency("TRY");
		
		transactionService.createTransaction(account, TransactionType.TRANSFER_OUT,new BigDecimal("1000.00"), 
				new BigDecimal("5000.00"), new BigDecimal("4000.00"), "test-reference-003");
		
		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionRepository).save(captor.capture());
		Transaction savedTransaction = captor.getValue();
		
		assertEquals(account, savedTransaction.getAccount());
		assertEquals(TransactionType.TRANSFER_OUT, savedTransaction.getType());
		assertEquals(new BigDecimal("1000.00"), savedTransaction.getAmount());
		assertEquals(new BigDecimal("5000.00"), savedTransaction.getBalanceBefore());
		assertEquals(new BigDecimal("4000.00"), savedTransaction.getBalanceAfter());
		assertEquals("TRY", savedTransaction.getCurrency());
		assertEquals("test-reference-003", savedTransaction.getReferenceNumber());

		assertNotNull(savedTransaction.getCreatedAt());
	
	}
		
// Gelen para transferinin geçmiş kaydı doğru şekilde oluşturulmalıdır.
	@Test
	void createTransaction_ShouldSaveTransferInTransactionSuccessfully() {
		Account account = new Account();
		account.setId(2L);
		account.setCurrency("TRY");
		
		transactionService.createTransaction(account, TransactionType.TRANSFER_IN,new BigDecimal("1000.00"), 
				new BigDecimal("2000.00"), new BigDecimal("3000.00"), "test-reference-004");
		
		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionRepository).save(captor.capture());
		Transaction savedTransaction = captor.getValue();
		
		assertEquals(account, savedTransaction.getAccount());
		assertEquals(TransactionType.TRANSFER_IN, savedTransaction.getType());
		assertEquals(new BigDecimal("1000.00"), savedTransaction.getAmount());
		assertEquals(new BigDecimal("2000.00"), savedTransaction.getBalanceBefore());
		assertEquals(new BigDecimal("3000.00"), savedTransaction.getBalanceAfter());
		assertEquals("TRY", savedTransaction.getCurrency());
		assertEquals("test-reference-004", savedTransaction.getReferenceNumber());

		assertNotNull(savedTransaction.getCreatedAt());
	}
	
// Belirli bir hesaba ait işlem geçmişi doğru şekilde döndürülmelidir.
	@Test
	void getTransactionsByAccountId_ShouldReturnTransactionsSuccessfully() {
		
		// Hesabı oluşturuyoruz.
		Account account = new Account();
		account.setId(1L);
		account.setCurrency("TRY");
		
	    // Birinci işlem kaydı.
		Transaction transaction1 = new Transaction();
		transaction1.setId(2L);
		transaction1.setAccount(account);
		transaction1.setType(TransactionType.WITHDRAW);
		transaction1.setAmount(new BigDecimal("500.00"));
		transaction1.setBalanceBefore(new BigDecimal("6500.00"));
		transaction1.setBalanceAfter(new BigDecimal("6000.00"));
		transaction1.setCurrency("TRY");
		transaction1.setReferenceNumber("test-reference-002");
		transaction1.setCreatedAt(LocalDateTime.of(2026, 11, 30, 14, 0));
		
		// İkinci işlem kaydı.
		Transaction transaction2 = new Transaction();
		transaction2.setId(1L);
		transaction2.setAccount(account);
		transaction2.setType(TransactionType.DEPOSIT);
		transaction2.setAmount(new BigDecimal("1500.00"));
		transaction2.setBalanceBefore(new BigDecimal("5000.00"));
		transaction2.setBalanceAfter(new BigDecimal("6500.00"));
		transaction2.setCurrency("TRY");
		transaction2.setReferenceNumber("test-reference-001");
		transaction2.setCreatedAt(LocalDateTime.of(2026, 11, 30, 13, 0));
		
	    // Hesabın mevcut olduğunu belirtiyoruz.
		when(accountRepository.existsById(1L)).thenReturn(true);
		
	    // Repository'nin iki işlem kaydı döndürmesini sağlıyoruz.
		when(transactionRepository.findByAccountIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(transaction1, transaction2));
		
		// Gerçek Service metodunu çağırıyoruz.
		List<TransactionResponse> result = transactionService.getTransactionsByAccountId(1L);
		
		// Listenin boş referans olmadığını ve iki kayıt içerdiğini doğruluyoruz.
		assertNotNull(result);
		assertEquals(2, result.size());
		
	    // Birinci DTO nesnesinin bilgilerini doğruluyoruz.
		assertEquals(2L, result.get(0).getId());
		assertEquals(1L, result.get(0).getAccountId());
		assertEquals(TransactionType.WITHDRAW, result.get(0).getType());
		assertEquals(new BigDecimal("500.00"), result.get(0).getAmount());
		assertEquals(new BigDecimal("6500.00"), result.get(0).getBalanceBefore());
		assertEquals(new BigDecimal("6000.00"), result.get(0).getBalanceAfter());
		assertEquals("TRY", result.get(0).getCurrency());
		assertEquals(transaction1.getReferenceNumber(), result.get(0).getReferenceNumber());
		assertEquals(transaction1.getCreatedAt(), result.get(0).getCreatedAt());
		
		// İkinci DTO nesnesinin bilgilerini doğruluyoruz.
	    assertEquals(1L, result.get(1).getId());
	    assertEquals(1L, result.get(1).getAccountId());
	    assertEquals(TransactionType.DEPOSIT, result.get(1).getType());
	    assertEquals(new BigDecimal("1500.00"), result.get(1).getAmount());
	    assertEquals(new BigDecimal("5000.00"), result.get(1).getBalanceBefore());
	    assertEquals(new BigDecimal("6500.00"), result.get(1).getBalanceAfter());
	    assertEquals("TRY", result.get(1).getCurrency());
	    assertEquals("test-reference-001", result.get(1).getReferenceNumber());
	    assertEquals(transaction2.getCreatedAt(), result.get(1).getCreatedAt());
		
		// Repository metodlarının çağrıldığını doğruluyoruz.
	    verify(accountRepository).existsById(1L);
	    verify(transactionRepository).findByAccountIdOrderByCreatedAtDesc(1L);
	}
	
// Hesap mevcut ancak işlem geçmişi yoksa boş liste döndürülmelidir.
	@Test
	void getTransactionsByAccountId_ShouldReturnEmptyList_WhenNoTransactionsExist() {
		
		// Hesabın mevcut olduğunu belirtiyoruz.
		when(accountRepository.existsById(1L)).thenReturn(true);
		
	    // Hesaba ait herhangi bir işlem kaydı bulunmadığını belirtiyoruz.
		when(transactionRepository.findByAccountIdOrderByCreatedAtDesc(1L)).thenReturn(List.of());
		
		// Gerçek Service metodunu çağırıyoruz.
		List<TransactionResponse> result = transactionService.getTransactionsByAccountId(1L);
		
		// Dönen listenin null olmadığını ve boş olduğunu doğruluyoruz.
		assertNotNull(result);
		assertTrue(result.isEmpty());
		
		verify(accountRepository).existsById(1L);
		verify(transactionRepository).findByAccountIdOrderByCreatedAtDesc(1L);
	}
		
// Hesap bulunamadığında işlem geçmişi sorgulanmadan exception fırlatılmalıdır.
	@Test
	void getTransactionsByAccountId_ShouldThrowException_WhenAccountNotFound() {
		
		// Hesabın mevcut olmadığını belirtiyoruz.
		when(accountRepository.existsById(999L)).thenReturn(false);
		
		// Beklenen exception
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> transactionService.getTransactionsByAccountId(999L));
		
		assertEquals("Hesap bulunamadı!", ex.getMessage());
		
		verify(accountRepository).existsById(999L);
		verifyNoInteractions(transactionRepository);
	}
	
// Aynı referans numarasına ait işlem kayıtları doğru şekilde döndürülmelidir.
	@Test
	void getTransactionsByReferenceNumber_ShouldReturnTransactionsSuccessfully() {
		
		// Ortak referans numarası oluşturuyoruz.
		String referenceNumber = "test-transfer-001";
		
		// Gönderen hesap
		Account senderAccount = new Account();
		senderAccount.setId(1L);
		senderAccount.setCurrency("TRY");
		
		// Alıcı hesap
		Account receiverAccount = new Account();
		receiverAccount.setId(2L);
		receiverAccount.setCurrency("TRY");
		
		// Giden transfer kaydı
		Transaction transaction1 = new Transaction();
		transaction1.setId(1L);
		transaction1.setAccount(senderAccount);
		transaction1.setType(TransactionType.TRANSFER_OUT);
		transaction1.setAmount(new BigDecimal("1000.00"));
		transaction1.setBalanceBefore(new BigDecimal("5000.00"));
		transaction1.setBalanceAfter(new BigDecimal("4000.00"));
		transaction1.setCurrency("TRY");
		transaction1.setReferenceNumber(referenceNumber);
		transaction1.setCreatedAt(LocalDateTime.of(2026, 11, 30, 14, 0));
		
		// Gelen transfer kaydı 
		Transaction transaction2 = new Transaction();
		transaction2.setId(2L);
		transaction2.setAccount(receiverAccount);
		transaction2.setType(TransactionType.TRANSFER_IN);
		transaction2.setAmount(new BigDecimal("1000.00"));
		transaction2.setBalanceBefore(new BigDecimal("2000.00"));
		transaction2.setBalanceAfter(new BigDecimal("3000.00"));
		transaction2.setCurrency("TRY");
		transaction2.setReferenceNumber(referenceNumber);
		transaction2.setCreatedAt(LocalDateTime.of(2026, 11, 30, 14, 0));
		
	    // Repository'nin aynı referansa ait iki işlem döndürmesini sağlıyoruz.
		when(transactionRepository.findByReferenceNumber(referenceNumber)).thenReturn(List.of(transaction1, transaction2));
		
	    // Gerçek Service metodunu çağırıyoruz.
		List<TransactionResponse> result = transactionService.getTransactionsByReferenceNumber(referenceNumber);
		
	    // Dönen listeyi doğruluyoruz.
		assertNotNull(result);
		assertEquals(2, result.size());
		
	    // Gönderen hesabın işlem kaydını doğruluyoruz.
		assertEquals(1L, result.get(0).getId());
		assertEquals(1L, result.get(0).getAccountId());
		assertEquals(TransactionType.TRANSFER_OUT, result.get(0).getType());
		assertEquals(new BigDecimal("1000.00"), result.get(0).getAmount());
	    assertEquals(new BigDecimal("5000.00"), result.get(0).getBalanceBefore());
	    assertEquals(new BigDecimal("4000.00"), result.get(0).getBalanceAfter());
	    assertEquals("TRY", result.get(0).getCurrency());
	    assertEquals(referenceNumber, result.get(0).getReferenceNumber());
	    assertEquals(transaction1.getCreatedAt(), result.get(0).getCreatedAt());

	    // Alıcı hesabın işlem kaydını doğruluyoruz.
	    assertEquals(2L, result.get(1).getId());
	    assertEquals(2L, result.get(1).getAccountId());
	    assertEquals(TransactionType.TRANSFER_IN, result.get(1).getType());
	    assertEquals(new BigDecimal("1000.00"), result.get(1).getAmount());
	    assertEquals(new BigDecimal("2000.00"), result.get(1).getBalanceBefore());
	    assertEquals(new BigDecimal("3000.00"), result.get(1).getBalanceAfter());
	    assertEquals("TRY", result.get(1).getCurrency());
	    assertEquals(referenceNumber, result.get(1).getReferenceNumber());
	    assertEquals(transaction2.getCreatedAt(), result.get(1).getCreatedAt());
		
	    // Repository sorgusunun gerçekleştirildiğini doğruluyoruz.
	    verify(transactionRepository).findByReferenceNumber(referenceNumber);
	    
	    // AccountRepository ile etkileşim olmadığını doğruluyoruz.
	    verifyNoInteractions(accountRepository);
	} 
	
// Referans numarasına ait işlem bulunamadığında exception fırlatılmalıdır.
	@Test
	void getTransactionsByReferenceNumber_ShouldThrowException_WhenReferenceNotFound() {
		
		String referenceNumber = "invalid-reference";
		
	    // Referans numarasına ait işlem bulunmadığını belirtiyoruz.
		when(transactionRepository.findByReferenceNumber(referenceNumber)).thenReturn(List.of());
				
	    // Beklenen exception'ın fırlatıldığını doğruluyoruz.
		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> transactionService.getTransactionsByReferenceNumber(referenceNumber));
		
		assertEquals("İşlem bulunamadı!", ex.getMessage());
		
		verify(transactionRepository).findByReferenceNumber(referenceNumber);
		
		verifyNoInteractions(accountRepository);
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
