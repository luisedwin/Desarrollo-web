package com.ejemplo.biblioteca.security;

import com.ejemplo.biblioteca.model.Usuario;
import com.ejemplo.biblioteca.repository.UsuarioRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

// Convierte un token JWT válido en el usuario autenticado.
// El rol se lee de la BD (no del token): si el admin cambia un rol o desactiva
// una cuenta, el cambio se aplica en la siguiente petición, sin esperar a que el token expire.
@Component
public class UsuarioJwtConverter implements Converter<@NonNull Jwt, @NonNull AbstractAuthenticationToken> {

    private final UsuarioRepository usuarioRepository;

    public UsuarioJwtConverter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public @NonNull AbstractAuthenticationToken convert(@NonNull Jwt jwt) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(jwt.getSubject())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .orElseThrow(() -> new DisabledException("La cuenta no existe o está desactivada"));
        @NonNull Collection<@NonNull GrantedAuthority> autoridades = Objects.requireNonNull(
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))
        );
        String correo = Objects.requireNonNull(usuario.getEmail(), "El correo del usuario es obligatorio");
        return new JwtAuthenticationToken(jwt, autoridades, correo);
    }
}
