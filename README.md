# Sistema de Gestión de Biblioteca

Sistema web integrado para gestionar el catálogo, los ejemplares, los socios y los préstamos de una biblioteca.

| Capa | Tecnología |
|---|---|
| Frontend | Angular 20 (componentes standalone, signals, formularios reactivos) |
| Backend | Spring Boot 4 · Spring Data JPA / Hibernate · Spring Security + JWT |
| Base de datos | PostgreSQL 17 |
| Documentación API | Swagger / OpenAPI (springdoc) |
| Pruebas | JUnit 5 · Mockito · MockMvc · Postman |
| Contenedores | Docker · Docker Compose |
| Despliegue | Render (backend) · Vercel (frontend) |

```
Angular ──REST/JSON──> Spring Boot (Controladores → Servicios → Repositorios JPA) ──> PostgreSQL
```

## Roles

| Acción | ADMIN | BIBLIOTECARIO | USUARIO (lector) |
|---|:-:|:-:|:-:|
| Ver catálogo (libros y ejemplares) | ✅ | ✅ | ✅ |
| Ver sus propios préstamos | — | — | ✅ |
| Panel con indicadores | ✅ | ✅ | ❌ |
| Registrar/editar socios | ✅ | ✅ | ❌ |
| Registrar préstamos y devoluciones | ✅ | ✅ | ❌ |
| Crear/editar/eliminar libros y ejemplares | ✅ | ❌ | ❌ |
| Eliminar socios | ✅ | ❌ | ❌ |
| Gestionar usuarios y roles | ✅ | ❌ | ❌ |

## Ejecutar en local

### Opción A: sin Docker

1. Base de datos: sigue `biblioteca-backend/database/README.md` (crear base `biblioteca` y ejecutar `02_tablas.sql`).
2. Backend:
   ```powershell
   cd biblioteca-backend
   copy .env.example .env   # y completa DB_PASSWORD, JWT_SECRET, ADMIN_PASSWORD
   .\mvnw spring-boot:run
   ```
3. Frontend:
   ```powershell
   cd biblioteca-frontend
   npm install
   npm start
   ```
4. Abre http://localhost:4200 — Swagger en http://localhost:8080/swagger-ui.html

### Opción B: con Docker

```powershell
docker compose up --build
```

- Frontend: http://localhost:8081
- Swagger: http://localhost:8080/swagger-ui.html
- Admin por defecto: `admin@biblioteca.com` / `admin1234` (cámbialo con las variables `ADMIN_EMAIL` y `ADMIN_PASSWORD`)

## Pruebas

```powershell
cd biblioteca-backend
.\mvnw test
```

- Pruebas unitarias de servicios (Mockito) y de integración de seguridad (MockMvc + H2).
- Colección Postman: `biblioteca-backend/postman/Biblioteca.postman_collection.json`
  (importar en Postman → ejecutar "Auth > Login admin" → el token se guarda solo).

## Endpoints principales

| Método | Ruta | Acceso |
|---|---|---|
| POST | `/api/v1/auth/login` · `/api/v1/auth/registro` | Público |
| GET | `/api/v1/libros` · `/api/v1/ejemplares` | Con sesión |
| GET | `/api/v1/prestamos/mios` | Con sesión |
| GET/POST/PUT | `/api/v1/socios` · `/api/v1/prestamos` · `/api/v1/dashboard` | ADMIN, BIBLIOTECARIO |
| POST/PUT/DELETE | `/api/v1/libros` · `/api/v1/ejemplares` | ADMIN |
| GET/POST/PUT | `/api/v1/usuarios` | ADMIN |

La documentación completa e interactiva está en Swagger.
