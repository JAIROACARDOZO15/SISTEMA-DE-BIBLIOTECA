
package com.biblioteca.servidorbiblioteca.controllers;

import com.biblioteca.servidorbiblioteca.entities.Autor;
import com.biblioteca.servidorbiblioteca.repositories.AutorRepository;
import com.biblioteca.servidorbiblioteca.websocket.BibliotecaWebSocket;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/autores")
@CrossOrigin(origins = "*")
public class AutorController {

    private final AutorRepository autorRepository;
    private final BibliotecaWebSocket bibliotecaWebSocket;

    public AutorController(
            AutorRepository autorRepository,
            BibliotecaWebSocket bibliotecaWebSocket) {
        this.autorRepository = autorRepository;
        this.bibliotecaWebSocket = bibliotecaWebSocket;
    }

    @GetMapping
    public List<Autor> listarAutores() {
        return autorRepository.findAll();
    }

    @GetMapping("/{id}")
    public Autor buscarAutor(@PathVariable Integer id) {
        return autorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Autor no encontrado"));
    }

    @PostMapping
    public ResponseEntity<Autor> registrarAutor(@RequestBody Autor autor) {

        autor.setId(null);

        Autor nuevoAutor = autorRepository.save(autor);

        bibliotecaWebSocket.publicarCambio(
                "AUTOR_CREADO",
                Map.of("id", nuevoAutor.getId())
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(nuevoAutor);
    }

    @PutMapping("/{id}")
    public Autor actualizarAutor(
            @PathVariable Integer id,
            @RequestBody Autor datos) {

        Autor autor = buscarAutor(id);

        autor.setNombre(datos.getNombre());
        autor.setApellido(datos.getApellido());
        autor.setNacionalidad(datos.getNacionalidad());

        Autor actualizado = autorRepository.save(autor);

        bibliotecaWebSocket.publicarCambio(
                "AUTOR_ACTUALIZADO",
                Map.of("id", actualizado.getId())
        );

        return actualizado;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarAutor(@PathVariable Integer id) {

        Autor autor = buscarAutor(id);

        autorRepository.delete(autor);

        bibliotecaWebSocket.publicarCambio(
                "AUTOR_ELIMINADO",
                Map.of("id", id)
        );

        return ResponseEntity.noContent().build();
    }
}
