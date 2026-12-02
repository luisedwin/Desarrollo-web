package com.ejemplo.biblioteca.dto;

import com.ejemplo.biblioteca.model.Rol;

// El admin crea cuentas de personal (ADMIN). Los lectores se registran solos
public record CrearUsuarioRequest(String email, String password, Rol rol) {
}
