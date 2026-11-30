package com.samet.bankmanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.samet.bankmanagement.entity.Transaction;

// Buradaki Transaction, Repository'nin hangi entity üzerinde çalışacağını; Long ise entity'nin primary key veri tipini belirtiyor.
public interface TransactionRepository extends JpaRepository<Transaction, Long>{

/*	
----- findByAccountIdOrderByCreatedAtDesc -----
findBy --> Belirli bir koşula göre kayıtları bul.
AccountId --> Hesabın ID değerine göre filtrele.
OrderBy --> Sonuçları sırala.
CreatedAt --> İşlem tarihini sıralama kriteri olarak kullan.
Desc --> Azalan sırada, yani en yeniden en eskiye getir.

SELECT *
FROM transactions
WHERE account_id = 1
ORDER BY created_at DESC;
*/	
	
    // Belirli bir hesaba ait işlem geçmişini en yeniden en eskiye doğru getirir.
	List<Transaction> findByAccountIdOrderByCreatedAtDesc(Long accountId);

    // Aynı referans numarasına sahip işlem kayıtlarını getirir.
	List<Transaction> findByReferenceNumber(String referenceNumber);
	
}
