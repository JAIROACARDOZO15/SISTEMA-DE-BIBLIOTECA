
package com.biblioteca.servidorbiblioteca.repositories;

import com.biblioteca.servidorbiblioteca.entities.Libro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LibroRepository extends JpaRepository<Libro, Integer> {

}
