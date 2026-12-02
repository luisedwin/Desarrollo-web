# Base de datos

## PostgreSQL local (desarrollo)

1. Crear la base: abre **pgAdmin** → servidor *PostgreSQL 17* → clic derecho en *Databases* → **Query Tool**,
   pega `postgresql/01_crear_base.sql` y ejecuta (F5).
2. Crear tablas y datos de ejemplo: selecciona la base **biblioteca** → **Query Tool**,
   pega `postgresql/02_tablas.sql` y ejecuta (F5).
3. En `biblioteca-backend/.env` pon la contraseña de tu usuario `postgres` en `DB_PASSWORD`.
4. Arranca el backend (`.\mvnw spring-boot:run`). La cuenta ADMIN se crea sola con `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

Desde consola (si `psql` está en el PATH):

```powershell
psql -U postgres -f postgresql/01_crear_base.sql
psql -U postgres -d biblioteca -f postgresql/02_tablas.sql
```

## Docker

`docker compose up --build` (en la carpeta raíz) crea su propio PostgreSQL y ejecuta `02_tablas.sql` automáticamente.

## Modelo relacional

```
libros 1 ──< N ejemplares 1 ──< N prestamos N >── 1 socios 1 ── 0..1 usuarios
```

| Tabla | Descripción |
|---|---|
| `libros` | Títulos del catálogo (ISBN único) |
| `ejemplares` | Copias físicas: código único, estado (DISPONIBLE, PRESTADO, MANTENIMIENTO, BAJA) |
| `socios` | Lectores inscritos (documento y email únicos) |
| `prestamos` | Préstamo de un ejemplar a un socio; un ejemplar no puede tener dos préstamos activos |
| `usuarios` | Cuentas de acceso: ADMIN, BIBLIOTECARIO o USUARIO (lector vinculado a un socio) |

## Supabase (versión anterior)

La carpeta `supabase/` conserva los scripts usados cuando la base estaba en Supabase.
