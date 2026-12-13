package com.vinicius.marveldexdestine.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;

/**
 * Entidade que representa cada versão alternativa, traje ou realidade do personagem
 * (ex: Doutor Destino Clássico Terra-616 vs God Emperor Doom Terra-15513).
 */
@Entity
@Table(name = "character_variants")
public class CharacterVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String variantName; // Nome da variante

    @Column(length = 80)
    private String universe = "Earth-616"; // Universo da variante

    private boolean isDefault; // Define se é a versão inicial exibida na Pokédex

    @Column(length = 255)
    private String pixelSpriteUrl; // URL do sprite 64x64 gerado (ex: "/sprites/doom_a1b2c3.png")

    // Paleta de cores dinâmicas que pintam a carcaça da Pokédex no Frontend
    @Column(length = 7)
    private String primaryShellHex = "#1E5631";   // Cor principal da carcaça

    @Column(length = 7)
    private String secondaryShellHex = "#B0B7BC"; // Cor secundária/detalhes

    // Power Grid Oficial da Marvel (escala de 1 a 7)
    private int intelligence = 4;
    private int strength = 4;
    private int speed = 4;
    private int durability = 4;
    private int energyProjection = 4;
    private int fightingSkills = 4;

    // Chave estrangeira (character_id) ligando esta variante ao personagem dono dela
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "character_id", nullable = false)
    @JsonBackReference // Impede loop infinito no JSON
    private Character character;

    // Getters e Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getVariantName() { return variantName; }
    public void setVariantName(String variantName) { this.variantName = variantName; }
    public String getUniverse() { return universe; }
    public void setUniverse(String universe) { this.universe = universe; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }
    public String getPixelSpriteUrl() { return pixelSpriteUrl; }
    public void setPixelSpriteUrl(String pixelSpriteUrl) { this.pixelSpriteUrl = pixelSpriteUrl; }
    public String getPrimaryShellHex() { return primaryShellHex; }
    public void setPrimaryShellHex(String primaryShellHex) { this.primaryShellHex = primaryShellHex; }
    public String getSecondaryShellHex() { return secondaryShellHex; }
    public void setSecondaryShellHex(String secondaryShellHex) { this.secondaryShellHex = secondaryShellHex; }
    public int getIntelligence() { return intelligence; }
    public void setIntelligence(int intelligence) { this.intelligence = intelligence; }
    public int getStrength() { return strength; }
    public void setStrength(int strength) { this.strength = strength; }
    public int getSpeed() { return speed; }
    public void setSpeed(int speed) { this.speed = speed; }
    public int getDurability() { return durability; }
    public void setDurability(int durability) { this.durability = durability; }
    public int getEnergyProjection() { return energyProjection; }
    public void setEnergyProjection(int energyProjection) { this.energyProjection = energyProjection; }
    public int getFightingSkills() { return fightingSkills; }
    public void setFightingSkills(int fightingSkills) { this.fightingSkills = fightingSkills; }
    public Character getCharacter() { return character; }
    public void setCharacter(Character character) { this.character = character; }
}