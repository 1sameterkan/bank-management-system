package com.samet.bankmanagement.exception;

public class ResourceNotFoundException extends RuntimeException{

	// Aranan kaynak bulunamadığında fırlatılan özel hata sınıfıdır.
	public ResourceNotFoundException(String message) {
        super(message);	  //super, üst sınıfı temsil eder. Burada üst sınıfımız RuntimeException.
        				  //super(message) ile üst sınıfın constructor'ını çağırıyor ve hata mesajını ona iletiyoruz.	

    }
}
// Custom Exception sınıflarını, uygulamada oluşan hataları türlerine göre ayırmak, 
//merkezi hata yönetimi sağlamak ve istemciye uygun HTTP durum kodları döndürmek için kullanıyoruz. 
