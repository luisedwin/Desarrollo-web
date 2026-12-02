package com.ejemplo.biblioteca.service;

import com.ejemplo.biblioteca.dto.DashboardResumen;
import com.ejemplo.biblioteca.repository.EjemplarRepository;
import com.ejemplo.biblioteca.repository.LibroRepository;
import com.ejemplo.biblioteca.repository.PrestamoRepository;
import com.ejemplo.biblioteca.repository.SocioRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class DashboardService {

    private static final int TOP_LIBROS = 5;

    private final LibroRepository libroRepository;
    private final EjemplarRepository ejemplarRepository;
    private final SocioRepository socioRepository;
    private final PrestamoRepository prestamoRepository;

    public DashboardService(LibroRepository libroRepository, EjemplarRepository ejemplarRepository,
                            SocioRepository socioRepository, PrestamoRepository prestamoRepository) {
        this.libroRepository = libroRepository;
        this.ejemplarRepository = ejemplarRepository;
        this.socioRepository = socioRepository;
        this.prestamoRepository = prestamoRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResumen obtenerResumen() {
        LocalDate hoy = LocalDate.now();
        return new DashboardResumen(
                libroRepository.count(),
                ejemplarRepository.count(),
                socioRepository.countByActivoTrue(),
                prestamoRepository.contarActivos(),
                prestamoRepository.contarVencidos(hoy),
                prestamoRepository.contarDesde(hoy.withDayOfMonth(1)),
                ejemplarRepository.contarPorEstado(),
                prestamoRepository.librosMasPrestados(PageRequest.of(0, TOP_LIBROS)),
                prestamoRepository.buscarVencidos(hoy));
    }
}
