package com.vinicius.marveldexdestine.repository;

import com.vinicius.marveldexdestine.model.AlignmentType;
import com.vinicius.marveldexdestine.model.Character;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Camada de acesso a dados para Personagens.
 * O Spring Data JPA gera consultas parametrizadas automaticamente (protegidas contra SQL Injection).
 */
public interface CharacterRepository extends JpaRepository<Character, Long> {

    // Busca por nome de herói ou identidade civil ignorando maiúsculas/minúsculas
    List<Character> findByNameContainingIgnoreCaseOrCivilianNameContainingIgnoreCase(String name, String civilianName);

    // Filtra por alinhamento (HERO, VILLAIN, ANTI_HERO, COSMIC_ENTITY)
    List<Character> findByAlignment(AlignmentType alignment);
}