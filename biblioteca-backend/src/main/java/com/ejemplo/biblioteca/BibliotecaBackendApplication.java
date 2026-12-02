package com.ejemplo.biblioteca;

import org.jspecify.annotations.NonNull;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BibliotecaBackendApplication {

    public static void main(String @NonNull[] args) {
        SpringApplication.run(BibliotecaBackendApplication.class, args);
    }

}
