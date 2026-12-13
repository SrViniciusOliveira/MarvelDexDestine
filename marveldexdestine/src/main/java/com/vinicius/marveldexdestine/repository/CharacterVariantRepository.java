package com.vinicius.marveldexdestine.repository;

import com.vinicius.marveldexdestine.model.CharacterVariant;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Camada de acesso a dados para Variantes do Multiverso.
 */
public interface CharacterVariantRepository extends JpaRepository<CharacterVariant, Long> {
}