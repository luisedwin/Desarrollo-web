package com.ejemplo.biblioteca.controller;

import com.ejemplo.biblioteca.dto.ActualizarUsuarioRequest;
import com.ejemplo.biblioteca.dto.CrearUsuarioRequest;
import com.ejemplo.biblioteca.dto.UsuarioResumen;
import com.ejemplo.biblioteca.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResumen> listar() {
        return usuarioService.obtenerTodos();
    }

    @PostMapping
    public ResponseEntity<UsuarioResumen> crear(@RequestBody CrearUsuarioRequest datos) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crearPersonal(datos));
    }

    @PutMapping("/{id}")
    public UsuarioResumen actualizar(@PathVariable Long id, @RequestBody ActualizarUsuarioRequest cambios,
                                     @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.actualizar(id, cambios, jwt.getSubject());
    }
}
