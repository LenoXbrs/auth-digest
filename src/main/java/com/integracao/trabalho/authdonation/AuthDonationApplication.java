package com.integracao.trabalho.authdonation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AuthDonationApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthDonationApplication.class, args);
    }

}
