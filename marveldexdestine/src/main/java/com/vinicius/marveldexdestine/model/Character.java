package com.vinicius.marveldexdestine.model;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Entidade principal que representa a tabela 'characters' no PostgreSQL.
 * Guarda os dados base do personagem e a lista de suas variantes do multiverso.
 */
@Entity
@Table(name = "characters")
public class Character {

    @Id // Chave primária gerada automaticamente pelo PostgreSQL (1, 2, 3...)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name; // Nome de herói/vilão (ex: "Doctor Doom")

    @Column(length = 120)
    private String civilianName; // Identidade secreta (ex: "Victor von Doom")

    @Enumerated(EnumType.STRING) // Salva o nome ("VILLAIN") como texto legível no banco em vez de número
    @Column(nullable = false, length = 30)
    private AlignmentType alignment;

    @Column(length = 150)
    private String firstAppearance; // HQ de estreia (ex: "Fantastic Four #5 (1962)")

    @Column(length = 1000)
    private String bio; // Resumo lido pela Pokédex

    // Relacionamento 1:N -> Um personagem pode ter várias variantes do multiverso.
    // cascade = ALL: ao salvar ou deletar o personagem, suas variantes vão junto.
    @OneToMany(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference // Evita loop infinito ao converter Character -> Variant -> Character em JSON
    private List<CharacterVariant> variants = new ArrayList<>();

    // Método auxiliar que garante a ligação nos dois sentidos (Personagem <-> Variante)
    public void addVariant(CharacterVariant variant) {
        variants.add(variant);
        variant.setCharacter(this);
    }

    // Getters e Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCivilianName() { return civilianName; }
    public void setCivilianName(String civilianName) { this.civilianName = civilianName; }
    public AlignmentType getAlignment() { return alignment; }
    public void setAlignment(AlignmentType alignment) { this.alignment = alignment; }
    public String getFirstAppearance() { return firstAppearance; }
    public void setFirstAppearance(String firstAppearance) { this.firstAppearance = firstAppearance; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public List<CharacterVariant> getVariants() { return variants; }
    public void setVariants(List<CharacterVariant> variants) { this.variants = variants; }
}