package com.ejemplo.biblioteca;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Objects;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Prueba de integración: levanta la app completa (con H2) y verifica quién puede hacer qué
@SpringBootTest
@AutoConfigureMockMvc
class SeguridadTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions ejecutar(RequestBuilder peticion) throws Exception {
        return mockMvc.perform(Objects.requireNonNull(peticion));
    }

    private String login(String email, String password) throws Exception {
        String cuerpo = "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
        String respuesta = ejecutar(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(Objects.requireNonNull(cuerpo)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    private String registrar(String documento, String email) throws Exception {
        String cuerpo = Objects.requireNonNull("""
                {"nombre":"Lucía","apellido":"Pérez","documento":"%s","email":"%s","password":"lectora-123"}
                """.formatted(documento, email));
        String respuesta = ejecutar(post("/api/v1/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("USUARIO"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(respuesta, "$.token");
    }

    @Test
    @DisplayName("Sin token no se puede consultar la API")
    void sinTokenDevuelve401() throws Exception {
        ejecutar(get("/api/v1/libros")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Login con contraseña incorrecta devuelve 401")
    void loginIncorrecto() throws Exception {
        ejecutar(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.com\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El admin puede gestionar todo")
    void adminTieneAccesoTotal() throws Exception {
        String token = login("admin@test.com", "admin-pruebas-123");

        ejecutar(get("/api/v1/socios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        ejecutar(get("/api/v1/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        ejecutar(post("/api/v1/libros").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Rayuela\",\"autor\":\"Julio Cortázar\"}"))
                .andExpect(status().isCreated());
        ejecutar(get("/api/v1/auth/yo").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
    }

    @Test
    @DisplayName("Un usuario registrado ve el catálogo y sus préstamos, pero no puede modificar")
    void usuarioSoloLectura() throws Exception {
        String token = registrar("40000001", "lucia@test.com");

        ejecutar(get("/api/v1/libros").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        ejecutar(get("/api/v1/ejemplares").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        ejecutar(get("/api/v1/prestamos/mios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        ejecutar(get("/api/v1/socios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        ejecutar(get("/api/v1/prestamos").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        ejecutar(get("/api/v1/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        ejecutar(post("/api/v1/libros").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Intento\",\"autor\":\"X\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("No se puede registrar dos veces el mismo email")
    void emailDuplicado() throws Exception {
        registrar("40000002", "repetido@test.com");
        ejecutar(post("/api/v1/auth/registro")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nombre":"Otro","apellido":"Más","documento":"40000003",
                         "email":"repetido@test.com","password":"otra-clave-1"}
                        """))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Un token falso es rechazado")
    void tokenFalso() throws Exception {
        ejecutar(get("/api/v1/libros").header("Authorization", "Bearer token.inventado.123"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El usuario lector inicial puede autenticarse y tiene sus permisos acotados")
    void usuarioInicialPuedeAutenticarse() throws Exception {
        String token = login("usuario@biblioteca.com", "usuario1234");
        ejecutar(get("/api/v1/auth/yo").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("USUARIO"))
                .andExpect(jsonPath("$.email").value("usuario@biblioteca.com"));

        // Puede consultar catálogo y ejemplares
        ejecutar(get("/api/v1/libros").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Tiene denegada la gestión administrativa
        ejecutar(get("/api/v1/socios").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("El administrador NO puede autocompletar usando la contraseña de usuario")
    void adminNoPuedeUsarPasswordDeAutocompletado() throws Exception {
        ejecutar(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@test.com\",\"password\":\"usuario1234\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("El endpoint de salud es público y responde ok")
    void saludEsPublico() throws Exception {
        ejecutar(get("/api/v1/salud"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"));
    }

    @Test
    @DisplayName("Un usuario registrado NO puede autenticarse usando la clave de demostración de otro usuario")
    void otroUsuarioNoPuedeUsarPasswordDemo() throws Exception {
        // Registramos un usuario con una contraseña propia diferente
        registrar("40000099", "persona.nueva@test.com");

        // No debe poder entrar con la contraseña de la cuenta demo
        ejecutar(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"persona.nueva@test.com\",\"password\":\"usuario1234\"}"))
                .andExpect(status().isUnauthorized());
    }
}
