package com.samet.bankmanagement.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Transfer işleminde yalnızca tutarı bilmemiz yeterli değil. Paranın hangi hesaptan hangi hesaba gönderileceğini de bilmemiz gerekiyor.

//Para transferi için kullanıcıdan alınacak verileri temsil eder.
public class TransferRequest {

	@NotNull(message = "Gönderen hesap ID boş bırakılamaz!")
	@Positive(message = "Gönderen hesap ID sıfırdan büyük olmalıdır!")
	private Long fromAccountId;
    
	// Para alacak hesabın ID bilgisi.
	@NotNull(message = "Alıcı hesap ID boş bırakılamaz!")
	@Positive(message = "Alıcı hesap ID sıfırdan büyük olmalıdır!")
	private Long toAccountId;
	
    // Transfer edilecek para tutarı.
    @NotNull(message = "Tutar boş bırakılamaz!")
    @Positive(message = "Tutar sıfırdan büyük olmalıdır!")
    @Digits(integer = 17, fraction = 2, message = "Geçersiz para tutarı!")
	private BigDecimal amount;
	
    // Getter & Setter Metodları : 
    
    public Long getFromAccountId() {
        return fromAccountId;
    }
    public void setFromAccountId(Long fromAccountId) {
        this.fromAccountId = fromAccountId;
    }

    public Long getToAccountId() {
        return toAccountId;
    }
    public void setToAccountId(Long toAccountId) {
        this.toAccountId = toAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }
    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

/*
 - Burada hesapların gerçekten var olup olmadığını veya bakiyelerinin yeterli olup olmadığını kontrol etmiyoruz o AccountService 'in işi.
 		---TransferRequest — Veri doğrulama---
			- ID değerleri null mı?
			- ID değerleri pozitif mi?
			- Tutar geçerli mi?	
*/	
}
