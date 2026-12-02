package com.ejemplo.biblioteca.dto;

import com.ejemplo.biblioteca.model.EstadoEjemplar;

// Resultado de la consulta JPQL "ejemplares agrupados por estado"
public record ConteoPorEstado(EstadoEjemplar estado, Long cantidad) {
}
