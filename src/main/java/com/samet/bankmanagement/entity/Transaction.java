package com.samet.bankmanagement.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "transactions")
public class Transaction {

// Her işlem kaydı PRIMARY KEY
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
// İşlem kaydının ait olduğu banka hesabı.
	@ManyToOne(fetch = FetchType.LAZY)	  // Bir işlem kaydını sorguladığımızda ilişkili Account nesnesinin hemen yüklenmesini zorunlu tutmuyoruz. Hesap bilgilerine ihtiyaç duyduğumuzda yüklenmesini amaçlıyoruz.
	@JoinColumn(name = "account_id", nullable = false)
	private Account account;
	
// Finansal işlemin türü.
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TransactionType type;
	
// Gerçekleştirilen işlemin parasal tutarı.
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;
	
// İşlem gerçekleşmeden önceki hesap bakiyesi.
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceBefore;

// İşlem gerçekleştikten sonraki hesap bakiyesi.
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;
	
// İşlemin gerçekleştiği para birimi
    @Column(nullable = false)
    private String currency;
	
// İşlemin gerçekleştirildiği tarih ve saat.
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
// Aynı finansal işleme ait kayıtların ilişkilendirilmesini sağlar.
    @Column(nullable = false)
    private String referenceNumber;    // Bilerek unique = true kullanmadık. Çünkü aynı transferin iki farklı işlem kaydı aynı referans numarasına sahip olacak.
    
// Constructor
    public Transaction() {
	   
    }
   
// Getter & Setter

   public Long getId() {
	   return id;
   }
   public void setId(Long id) {
	   this.id = id;
   }

   public Account getAccount() {
	   return account;
   }
   public void setAccount(Account account) {
	   this.account = account;
   }

   public TransactionType getType() {
	   return type;
   }
   public void setType(TransactionType type) {
	   this.type = type;
   }

   public BigDecimal getAmount() {
	   return amount;
   }
   public void setAmount(BigDecimal amount) {
	   this.amount = amount;
   }

   public BigDecimal getBalanceBefore() {
	   return balanceBefore;
   }
   public void setBalanceBefore(BigDecimal balanceBefore) {
	   this.balanceBefore = balanceBefore;
   }

   public BigDecimal getBalanceAfter() {
	   return balanceAfter;
   }
   public void setBalanceAfter(BigDecimal balanceAfter) {
	   this.balanceAfter = balanceAfter;
   }

   public String getCurrency() {
	   return currency;
   }
   public void setCurrency(String currency) {
	   this.currency = currency;
   }

   public LocalDateTime getCreatedAt() {
	   return createdAt;
   }
   public void setCreatedAt(LocalDateTime createdAt) {
	   this.createdAt = createdAt;
   }

   public String getReferenceNumber() {
	   return referenceNumber;
   }
   public void setReferenceNumber(String referenceNumber) {
	   this.referenceNumber = referenceNumber;
   }
}
