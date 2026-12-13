package com.vinicius.marveldexdestine.dto;

import com.vinicius.marveldexdestine.model.AlignmentType;
import jakarta.validation.constraints.*;

/**
 * DTO (Data Transfer Object) imutável para receber dados de cadastro com validação automática.
 * Impede Over-Posting (alteração indevida de campos internos como ID) e valida formatos.
 */
public record CreateCharacterRequest(
        @NotBlank(message = "O nome do personagem é obrigatório.")
        @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
        String name,

        @Size(max = 120)
        String civilianName,

        @NotNull(message = "O alinhamento é obrigatório (HERO, VILLAIN, ANTI_HERO, COSMIC_ENTITY).")
        AlignmentType alignment,

        @Size(max = 150)
        String firstAppearance,

        @Size(max = 1000)
        String bio,

        // Dados da variante inicial
        @NotBlank(message = "O nome da variante inicial é obrigatório.")
        @Size(max = 120)
        String variantName,

        @Size(max = 80)
        String universe,

        // Expressão regular que exige formato Hexadecimal válido (ex: #1E5631)
        @Pattern(regexp = "^#([A-Fa-f0-9]{6})$", message = "Cor primária inválida. Use formato #RRGGBB.")
        String primaryShellHex,

        @Pattern(regexp = "^#([A-Fa-f0-9]{6})$", message = "Cor secundária inválida. Use formato #RRGGBB.")
        String secondaryShellHex,

        // Restringe os atributos à escala oficial Marvel (1 a 7)
        @Min(1) @Max(7) int intelligence,
        @Min(1) @Max(7) int strength,
        @Min(1) @Max(7) int speed,
        @Min(1) @Max(7) int durability,
        @Min(1) @Max(7) int energyProjection,
        @Min(1) @Max(7) int fightingSkills
) {}