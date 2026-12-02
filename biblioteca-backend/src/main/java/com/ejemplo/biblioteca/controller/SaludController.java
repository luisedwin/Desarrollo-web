package com.ejemplo.biblioteca.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

// Endpoint público para comprobar que el servicio está en línea
@RestController
@RequestMapping("/api/v1/salud")
public class SaludController {

    @GetMapping
    public Map<String, String> estado() {
        return Map.of("estado", "ok");
    }
}
