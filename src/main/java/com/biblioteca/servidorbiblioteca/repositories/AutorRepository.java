
package com.biblioteca.servidorbiblioteca.repositories;

import com.biblioteca.servidorbiblioteca.entities.Autor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutorRepository extends JpaRepository<Autor, Integer> {

}
