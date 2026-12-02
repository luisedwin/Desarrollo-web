package com.ejemplo.biblioteca.service;

import com.ejemplo.biblioteca.dto.ActualizarUsuarioRequest;
import com.ejemplo.biblioteca.dto.CrearUsuarioRequest;
import com.ejemplo.biblioteca.dto.UsuarioResumen;
import com.ejemplo.biblioteca.model.Rol;
import com.ejemplo.biblioteca.model.Usuario;
import com.ejemplo.biblioteca.repository.UsuarioRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

// Gestión de cuentas y roles (solo ADMIN)
@Service
public class UsuarioService {

    private static final int LARGO_MINIMO_PASSWORD = 8;

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumen> obtenerTodos() {
        return usuarioRepository.findAll(Sort.by("rol", "email")).stream()
                .map(UsuarioResumen::de)
                .toList();
    }

    @Transactional
    public UsuarioResumen crearPersonal(CrearUsuarioRequest datos) {
        if (datos.rol() == null || datos.rol() == Rol.USUARIO) {
            throw new IllegalArgumentException(
                    "Aquí solo se crean cuentas de ADMIN; los lectores se registran desde 'Crear cuenta'");
        }
        String email = datos.email() == null ? "" : datos.email().trim().toLowerCase();
        if (email.isEmpty() || !email.contains("@")) {
            throw new IllegalArgumentException("Ingresa un email válido");
        }
        if (datos.password() == null || datos.password().length() < LARGO_MINIMO_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos " + LARGO_MINIMO_PASSWORD + " caracteres");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("Ya existe una cuenta con ese email");
        }
        Usuario usuario = new Usuario(email, passwordEncoder.encode(datos.password()), datos.rol(), null);
        return UsuarioResumen.de(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResumen actualizar(Long id, ActualizarUsuarioRequest cambios, String emailAdminActual) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Usuario no encontrado con ID: " + id));
        boolean esElMismo = usuario.getEmail().equalsIgnoreCase(emailAdminActual);

        if (cambios.rol() != null && cambios.rol() != usuario.getRol()) {
            if (esElMismo) {
                throw new IllegalStateException("No puedes cambiar tu propio rol");
            }
            // Un lector necesita su ficha de socio para tener préstamos
            if (cambios.rol() == Rol.USUARIO && usuario.getSocio() == null) {
                throw new IllegalStateException("Solo las cuentas vinculadas a un socio pueden tener el rol USUARIO");
            }
            asegurarQueQuedeUnAdmin(usuario);
            usuario.setRol(cambios.rol());
        }

        if (cambios.activo() != null && !cambios.activo().equals(usuario.getActivo())) {
            if (esElMismo) {
                throw new IllegalStateException("No puedes desactivar tu propia cuenta");
            }
            if (!cambios.activo()) {
                asegurarQueQuedeUnAdmin(usuario);
            }
            usuario.setActivo(cambios.activo());
        }

        return UsuarioResumen.de(usuarioRepository.save(usuario));
    }

    // Evita quedarse sin ningún administrador activo
    private void asegurarQueQuedeUnAdmin(Usuario usuarioQueCambia) {
        boolean esAdminActivo = usuarioQueCambia.getRol() == Rol.ADMIN && Boolean.TRUE.equals(usuarioQueCambia.getActivo());
        if (esAdminActivo && usuarioRepository.countByRolAndActivoTrue(Rol.ADMIN) <= 1) {
            throw new IllegalStateException("Debe quedar al menos un administrador activo");
        }
    }
}
