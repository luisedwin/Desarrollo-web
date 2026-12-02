package com.ejemplo.biblioteca.dto;

import com.ejemplo.biblioteca.model.Rol;
import com.ejemplo.biblioteca.model.Usuario;

// Vista pública de una cuenta: nunca incluye el hash de la contraseña
public record UsuarioResumen(Long id, String email, String nombre, Rol rol, boolean activo, Long socioId) {

    public static UsuarioResumen de(Usuario usuario) {
        return new UsuarioResumen(
                usuario.getId(),
                usuario.getEmail(),
                usuario.getNombreVisible(),
                usuario.getRol(),
                Boolean.TRUE.equals(usuario.getActivo()),
                usuario.getSocio() != null ? usuario.getSocio().getId() : null);
    }
}
