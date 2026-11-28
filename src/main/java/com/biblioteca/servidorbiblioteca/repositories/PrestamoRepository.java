
package com.biblioteca.servidorbiblioteca.repositories;

import com.biblioteca.servidorbiblioteca.entities.Prestamo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PrestamoRepository extends JpaRepository<Prestamo, Integer> {

}
