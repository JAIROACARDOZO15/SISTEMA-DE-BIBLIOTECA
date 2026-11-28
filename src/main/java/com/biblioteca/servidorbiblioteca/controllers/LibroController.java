
package com.biblioteca.servidorbiblioteca.controllers;

import com.biblioteca.servidorbiblioteca.entities.Autor;
import com.biblioteca.servidorbiblioteca.entities.Libro;
import com.biblioteca.servidorbiblioteca.repositories.AutorRepository;
import com.biblioteca.servidorbiblioteca.repositories.LibroRepository;
import com.biblioteca.servidorbiblioteca.websocket.BibliotecaWebSocket;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/libros")
@CrossOrigin(origins = "*")
public class LibroController {

    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;
    private final BibliotecaWebSocket bibliotecaWebSocket;

    public LibroController(
            LibroRepository libroRepository,
            AutorRepository autorRepository,
            BibliotecaWebSocket bibliotecaWebSocket) {

        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
        this.bibliotecaWebSocket = bibliotecaWebSocket;
    }

    @GetMapping
    public List<Libro> listarLibros() {
        return libroRepository.findAll();
    }

    @GetMapping("/{id}")
    public Libro buscarLibro(@PathVariable Integer id) {
        return libroRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Libro no encontrado"));
    }

    @PostMapping
    public ResponseEntity<Libro> registrarLibro(
            @RequestBody LibroRequest datos) {

        Autor autor = buscarAutor(datos.idAutor());

        Libro libro = new Libro(
                datos.titulo(),
                autor,
                datos.isbn(),
                datos.genero(),
                datos.anio(),
                datos.ejemplares()
        );

        Libro nuevoLibro = libroRepository.save(libro);

        bibliotecaWebSocket.publicarCambio(
                "LIBRO_CREADO",
                Map.of("id", nuevoLibro.getId())
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(nuevoLibro);
    }

    @PutMapping("/{id}")
    public Libro actualizarLibro(
            @PathVariable Integer id,
            @RequestBody LibroRequest datos) {

        Libro libro = buscarLibro(id);
        Autor autor = buscarAutor(datos.idAutor());

        libro.setTitulo(datos.titulo());
        libro.setAutor(autor);
        libro.setIsbn(datos.isbn());
        libro.setGenero(datos.genero());
        libro.setAnio(datos.anio());
        libro.setEjemplares(datos.ejemplares());

        Libro actualizado = libroRepository.save(libro);

        bibliotecaWebSocket.publicarCambio(
                "LIBRO_ACTUALIZADO",
                Map.of("id", actualizado.getId())
        );

        return actualizado;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarLibro(@PathVariable Integer id) {

        Libro libro = buscarLibro(id);

        libroRepository.delete(libro);

        bibliotecaWebSocket.publicarCambio(
                "LIBRO_ELIMINADO",
                Map.of("id", id)
        );

        return ResponseEntity.noContent().build();
    }

    private Autor buscarAutor(Integer idAutor) {
        return autorRepository.findById(idAutor)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El autor no existe"));
    }

    public record LibroRequest(
            String titulo,
            Integer idAutor,
            String isbn,
            String genero,
            Integer anio,
            Integer ejemplares
    ) {
    }
}
