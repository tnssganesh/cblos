package com.banking.cblos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CblosApplication {

	public static void main(String[] args) {
		SpringApplication.run(CblosApplication.class, args);
		System.out.println("Server Started Successfully");
	}

}
