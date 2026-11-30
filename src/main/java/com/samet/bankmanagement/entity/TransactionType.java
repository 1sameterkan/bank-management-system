package com.samet.bankmanagement.entity;

// Bankacılık sisteminde gerçekleştirilebilecek finansal işlem türlerini belirler.
public enum TransactionType {

    DEPOSIT,       // Para yatırma
    WITHDRAW,      // Para çekme
    TRANSFER_IN,   // Gelen para transferi
    TRANSFER_OUT   // Giden para transferi

}