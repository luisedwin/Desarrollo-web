-- =====================================================================
--  Paso 1: crear la base de datos (ejecutar conectado a la base "postgres")
--  pgAdmin > clic derecho en "Databases" > Query Tool > pegar > F5
--  o en consola:  psql -U postgres -f 01_crear_base.sql
-- =====================================================================
create database biblioteca
    with encoding 'UTF8'
    template template0;
