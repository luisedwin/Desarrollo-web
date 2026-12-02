package com.ejemplo.biblioteca.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final List<String> ORIGENES_POR_DEFECTO = List.of(
            "http://localhost:4200",
            "http://127.0.0.1:4200"
    );

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           @NonNull UsuarioJwtConverter usuarioJwtConverter) throws Exception {
        http
                .cors(Customizer.withDefaults())
                // API stateless con JWT: no hay cookies de sesión, así que CSRF no aplica
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer.policy(
                                ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        // Públicos: estado de salud, iniciar sesión y crear cuenta
                        .requestMatchers(HttpMethod.GET, "/api/v1/salud").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/registro").permitAll()
                        // Cualquier usuario con sesión: su perfil, sus préstamos y el catálogo
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/yo", "/api/v1/prestamos/mios").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/libros/**", "/api/v1/ejemplares/**").authenticated()
                        // Todo lo demás de la API (crear, editar, borrar, socios, préstamos, panel): solo ADMIN
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                // Valida el header "Authorization: Bearer <token>" y verifica rol/estado activo en BD
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(
                        token -> usuarioJwtConverter.convert(Objects.requireNonNull(token)))));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:}") String origenesPermitidos) {
        List<String> origenes = new ArrayList<>();
        if (origenesPermitidos != null && !origenesPermitidos.isBlank()) {
            for (String parte : origenesPermitidos.split(",")) {
                String limpio = parte.trim();
                if (!limpio.isEmpty()) {
                    origenes.add(limpio);
                }
            }
        }
        if (origenes.isEmpty()) {
            origenes.addAll(ORIGENES_POR_DEFECTO);
        }

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin", "X-Requested-With"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Verifica email + contraseña contra la tabla usuarios (usado solo en el login)
    @Bean
    public AuthenticationManager authenticationManager(@NonNull UserDetailsService userDetailsService,
                                                       @NonNull PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(userDetailsService);
        proveedor.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(proveedor);
    }

    // Clave secreta para firmar los tokens (HS256). Viene de JWT_SECRET en el .env
    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secreto) {
        if (secreto == null || secreto.length() < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
        }
        return new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(@NonNull SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(Objects.requireNonNull(jwtSecretKey)));
    }

    @Bean
    public JwtDecoder jwtDecoder(@NonNull SecretKey jwtSecretKey) {
        return NimbusJwtDecoder.withSecretKey(Objects.requireNonNull(jwtSecretKey))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}
