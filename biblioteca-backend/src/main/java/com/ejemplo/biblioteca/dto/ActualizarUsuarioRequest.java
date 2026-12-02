package com.ejemplo.biblioteca.dto;

import com.ejemplo.biblioteca.model.Rol;

// Cambios que el admin puede hacer sobre una cuenta (los campos null no se modifican)
public record ActualizarUsuarioRequest(Rol rol, Boolean activo) {
}
