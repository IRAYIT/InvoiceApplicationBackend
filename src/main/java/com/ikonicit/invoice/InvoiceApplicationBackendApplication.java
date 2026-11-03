package com.ikonicit.invoice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class InvoiceApplicationBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(InvoiceApplicationBackendApplication.class, args);
	}

}
