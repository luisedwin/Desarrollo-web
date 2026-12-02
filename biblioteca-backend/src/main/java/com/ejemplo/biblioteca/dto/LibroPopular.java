package com.ejemplo.biblioteca.dto;

// Resultado de la consulta JPQL "libros más prestados" (se construye con "select new ...")
public record LibroPopular(Long libroId, String titulo, String autor, Long vecesPrestado) {
}
