package com.integracao.trabalho.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Usuário: o lado do doador no Doa+.
 * O doador segue instituições e é avisado quando uma delas publica uma campanha.
 * Os avisos chegam pelo RabbitMQ, publicados pela Donations API.
 */
@SpringBootApplication
public class UsuarioApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(UsuarioApiApplication.class, args);
    }

}
