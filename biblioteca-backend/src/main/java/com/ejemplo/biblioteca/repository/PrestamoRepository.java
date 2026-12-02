package com.ejemplo.biblioteca.repository;

import com.ejemplo.biblioteca.dto.LibroPopular;
import com.ejemplo.biblioteca.model.Prestamo;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    List<Prestamo> findBySocioIdOrderByFechaPrestamoDescIdDesc(Long socioId);

    @Query("select count(p) from Prestamo p where p.fechaDevolucionReal is null")
    long contarActivos();

    @Query("select count(p) from Prestamo p where p.fechaDevolucionReal is null and p.fechaDevolucionPrevista < :hoy")
    long contarVencidos(@Param("hoy") LocalDate hoy);

    @Query("select count(p) from Prestamo p where p.fechaPrestamo >= :desde")
    long contarDesde(@Param("desde") LocalDate desde);

    @Query("select new com.ejemplo.biblioteca.dto.LibroPopular(l.id, l.titulo, l.autor, count(p)) " +
            "from Prestamo p join p.ejemplar e join e.libro l " +
            "group by l.id, l.titulo, l.autor order by count(p) desc")
    List<LibroPopular> librosMasPrestados(Pageable pageable);

    @Query("select p from Prestamo p where p.fechaDevolucionReal is null and p.fechaDevolucionPrevista < :hoy " +
            "order by p.fechaDevolucionPrevista asc")
    List<Prestamo> buscarVencidos(@Param("hoy") LocalDate hoy);
}
