package com.ejemplo.biblioteca.dto;

import com.ejemplo.biblioteca.model.Prestamo;

import java.util.List;

// Indicadores del panel de inicio del personal
public record DashboardResumen(
        long totalLibros,
        long totalEjemplares,
        long sociosActivos,
        long prestamosActivos,
        long prestamosVencidos,
        long prestamosDelMes,
        List<ConteoPorEstado> ejemplaresPorEstado,
        List<LibroPopular> librosMasPrestados,
        List<Prestamo> vencidos) {
}
