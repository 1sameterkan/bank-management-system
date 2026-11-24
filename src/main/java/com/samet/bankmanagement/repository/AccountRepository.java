package com.samet.bankmanagement.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.samet.bankmanagement.entity.Account;

/*
Neden interface? Çünkü temel veritabanı işlemlerini Spring Data JPA bizim için otomatik uygulayacak. 
Biz yalnızca hangi repository'nin hangi entity ile çalışacağını belirteceğiz.
*/
public interface AccountRepository extends JpaRepository<Account, Long>{

	// Belirtilen müşteriye ait hesapları getirir.
	List<Account> findByCustomer_Id(Long customerId);
	
	
/*
Account: Bu repository hangi Entity ile çalışacak?
Long: Account tablosundaki ID'nin veri tipi ne?    

JpaRepository sayesinde şimdiden şu işlemlere sahibiz:

save()	Hesap kaydetme/güncelleme
findAll()	Bütün hesapları getirme
findById()	ID ile hesap bulma
delete()	Hesap silme
existsById()	ID mevcut mu kontrol etme

Bunları kendimiz yazmadık. Spring Data JPA sağlıyor.
*/
}
