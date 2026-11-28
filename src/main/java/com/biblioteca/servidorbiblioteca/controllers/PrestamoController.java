
package com.biblioteca.servidorbiblioteca.controllers;

import com.biblioteca.servidorbiblioteca.entities.EstadoPrestamo;
import com.biblioteca.servidorbiblioteca.entities.Libro;
import com.biblioteca.servidorbiblioteca.entities.Prestamo;
import com.biblioteca.servidorbiblioteca.repositories.LibroRepository;
import com.biblioteca.servidorbiblioteca.repositories.PrestamoRepository;
import com.biblioteca.servidorbiblioteca.websocket.BibliotecaWebSocket;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/prestamos")
@CrossOrigin(origins = "*")
public class PrestamoController {

    private final PrestamoRepository prestamoRepository;
    private final LibroRepository libroRepository;
    private final BibliotecaWebSocket bibliotecaWebSocket;

    public PrestamoController(
            PrestamoRepository prestamoRepository,
            LibroRepository libroRepository,
            BibliotecaWebSocket bibliotecaWebSocket) {

        this.prestamoRepository = prestamoRepository;
        this.libroRepository = libroRepository;
        this.bibliotecaWebSocket = bibliotecaWebSocket;
    }

    @GetMapping
    public List<Prestamo> listarPrestamos() {
        return prestamoRepository.findAll();
    }

    @GetMapping("/{id}")
    public Prestamo buscarPrestamo(@PathVariable Integer id) {
        return prestamoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Prestamo no encontrado"));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Prestamo> registrarPrestamo(
            @RequestBody PrestamoRequest datos) {

        validarDatos(datos);

        Libro libro = buscarLibro(datos.idLibro());

        if (libro.getEjemplares() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No hay ejemplares disponibles");
        }

        libro.setEjemplares(libro.getEjemplares() - 1);
        libroRepository.save(libro);

        Prestamo prestamo = new Prestamo(
                datos.solicitante(),
                libro,
                datos.fechaPrestamo(),
                datos.fechaDevolucion(),
                EstadoPrestamo.ACTIVO
        );

        Prestamo nuevo = prestamoRepository.save(prestamo);

        bibliotecaWebSocket.publicarCambio(
                "PRESTAMO_CREADO",
                Map.of("id", nuevo.getId(), "idLibro", libro.getId())
        );

        bibliotecaWebSocket.publicarCambio(
                "LIBRO_ACTUALIZADO",
                Map.of("id", libro.getId())
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(nuevo);
    }

    @PutMapping("/{id}")
    @Transactional
    public Prestamo actualizarPrestamo(
            @PathVariable Integer id,
            @RequestBody PrestamoRequest datos) {

        validarDatos(datos);

        Prestamo prestamo = buscarPrestamo(id);
        Libro anterior = prestamo.getLibro();
        Libro nuevo = buscarLibro(datos.idLibro());

        boolean activo = prestamo.getEstado() != EstadoPrestamo.DEVUELTO;

        if (activo && !anterior.getId().equals(nuevo.getId())) {

            if (nuevo.getEjemplares() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "No hay ejemplares del nuevo libro");
            }

            anterior.setEjemplares(anterior.getEjemplares() + 1);
            nuevo.setEjemplares(nuevo.getEjemplares() - 1);

            libroRepository.save(anterior);
            libroRepository.save(nuevo);
        }

        prestamo.setSolicitante(datos.solicitante());
        prestamo.setLibro(nuevo);
        prestamo.setFechaPrestamo(datos.fechaPrestamo());
        prestamo.setFechaDevolucion(datos.fechaDevolucion());

        Prestamo actualizado = prestamoRepository.save(prestamo);

        bibliotecaWebSocket.publicarCambio(
                "PRESTAMO_ACTUALIZADO",
                Map.of("id", id)
        );

        if (activo) {
            bibliotecaWebSocket.publicarCambio(
                    "LIBRO_ACTUALIZADO",
                    Map.of("id", anterior.getId())
            );

            if (!anterior.getId().equals(nuevo.getId())) {
                bibliotecaWebSocket.publicarCambio(
                        "LIBRO_ACTUALIZADO",
                        Map.of("id", nuevo.getId())
                );
            }
        }

        return actualizado;
    }

    @PatchMapping("/{id}/devolver")
    @Transactional
    public Prestamo devolverPrestamo(@PathVariable Integer id) {

        Prestamo prestamo = buscarPrestamo(id);

        if (prestamo.getEstado() == EstadoPrestamo.DEVUELTO) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El prestamo ya fue devuelto");
        }

        Libro libro = prestamo.getLibro();
        libro.setEjemplares(libro.getEjemplares() + 1);

        libroRepository.save(libro);

        prestamo.setEstado(EstadoPrestamo.DEVUELTO);

        Prestamo actualizado = prestamoRepository.save(prestamo);

        bibliotecaWebSocket.publicarCambio(
                "PRESTAMO_DEVUELTO",
                Map.of("id", id)
        );

        bibliotecaWebSocket.publicarCambio(
                "LIBRO_ACTUALIZADO",
                Map.of("id", libro.getId())
        );

        return actualizado;
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> eliminarPrestamo(@PathVariable Integer id) {

        Prestamo prestamo = buscarPrestamo(id);

        if (prestamo.getEstado() != EstadoPrestamo.DEVUELTO) {
            Libro libro = prestamo.getLibro();
            libro.setEjemplares(libro.getEjemplares() + 1);
            libroRepository.save(libro);

            bibliotecaWebSocket.publicarCambio(
                    "LIBRO_ACTUALIZADO",
                    Map.of("id", libro.getId())
            );
        }

        prestamoRepository.delete(prestamo);

        bibliotecaWebSocket.publicarCambio(
                "PRESTAMO_ELIMINADO",
                Map.of("id", id)
        );

        return ResponseEntity.noContent().build();
    }

    private Libro buscarLibro(Integer id) {
        return libroRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Libro no encontrado"));
    }

    private void validarDatos(PrestamoRequest datos) {

        if (datos.solicitante() == null ||
                datos.solicitante().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El solicitante es obligatorio");
        }

        if (datos.idLibro() == null ||
                datos.fechaPrestamo() == null ||
                datos.fechaDevolucion() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Todos los datos son obligatorios");
        }

        if (datos.fechaDevolucion().isBefore(datos.fechaPrestamo())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha de devolucion no puede ser anterior al prestamo");
        }
    }

    public record PrestamoRequest(
            String solicitante,
            Integer idLibro,
            LocalDate fechaPrestamo,
            LocalDate fechaDevolucion
    ) {
    }
}
