package com.vinicius.marveldexdestine.controller;

import com.vinicius.marveldexdestine.dto.CreateCharacterRequest;
import com.vinicius.marveldexdestine.model.AlignmentType;
import com.vinicius.marveldexdestine.model.Character;
import com.vinicius.marveldexdestine.model.CharacterVariant;
import com.vinicius.marveldexdestine.repository.CharacterRepository;
import com.vinicius.marveldexdestine.repository.CharacterVariantRepository;
import com.vinicius.marveldexdestine.service.MarvelImportService;
import com.vinicius.marveldexdestine.service.SpritePixelizerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/characters")
public class CharacterController {

    private final CharacterRepository characterRepo;
    private final CharacterVariantRepository variantRepo;
    private final SpritePixelizerService pixelizerService;
    private final MarvelImportService marvelImportService;

    public CharacterController(CharacterRepository characterRepo,
                               CharacterVariantRepository variantRepo,
                               SpritePixelizerService pixelizerService,
                               MarvelImportService marvelImportService) {
        this.characterRepo = characterRepo;
        this.variantRepo = variantRepo;
        this.pixelizerService = pixelizerService;
        this.marvelImportService = marvelImportService;
    }

    // 1. LISTAR E FILTRAR PERSONAGENS (GET /api/characters)
    @GetMapping
    public List<Character> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AlignmentType alignment) {

        if (search != null && !search.isBlank()) {
            return characterRepo.findByNameContainingIgnoreCaseOrCivilianNameContainingIgnoreCase(search.trim(), search.trim());
        }
        if (alignment != null) {
            return characterRepo.findByAlignment(alignment);
        }
        return characterRepo.findAll();
    }

    // 2. BUSCAR UM PERSONAGEM PELO ID (GET /api/characters/1)
    @GetMapping("/{id}")
    public ResponseEntity<Character> getById(@PathVariable Long id) {
        return characterRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // 3. CADASTRAR NOVO PERSONAGEM + VARIANTE INICIAL (POST /api/characters)
    @PostMapping
    public ResponseEntity<Character> create(@Valid @RequestBody CreateCharacterRequest req) {
        Character character = new Character();
        character.setName(req.name());
        character.setCivilianName(req.civilianName());
        character.setAlignment(req.alignment());
        character.setFirstAppearance(req.firstAppearance());
        character.setBio(req.bio());

        CharacterVariant variant = new CharacterVariant();
        variant.setVariantName(req.variantName());
        variant.setUniverse(req.universe() != null && !req.universe().isBlank() ? req.universe() : "Earth-616");
        variant.setDefault(true);
        variant.setPrimaryShellHex(req.primaryShellHex() != null ? req.primaryShellHex() : "#1E5631");
        variant.setSecondaryShellHex(req.secondaryShellHex() != null ? req.secondaryShellHex() : "#B0B7BC");
        variant.setIntelligence(req.intelligence());
        variant.setStrength(req.strength());
        variant.setSpeed(req.speed());
        variant.setDurability(req.durability());
        variant.setEnergyProjection(req.energyProjection());
        variant.setFightingSkills(req.fightingSkills());

        character.addVariant(variant);
        Character saved = characterRepo.save(character);

        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    // 4. UPLOAD DE IMAGEM -> SPRITE PIXEL ART 64x64 (POST /api/characters/variants/1/sprite)
    @PostMapping("/variants/{variantId}/sprite")
    public ResponseEntity<?> uploadSprite(
            @PathVariable Long variantId,
            @RequestParam("file") MultipartFile file) {

        return variantRepo.findById(variantId).map(variant -> {
            try {
                String spriteUrl = pixelizerService.convertToPixelSprite(file, variant.getVariantName());
                variant.setPixelSpriteUrl(spriteUrl);
                variantRepo.save(variant);
                return ResponseEntity.ok(variant);
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body(e.getMessage());
            } catch (IOException e) {
                return ResponseEntity.internalServerError().body("Erro ao processar a imagem.");
            }
        }).orElse(ResponseEntity.notFound().build());
    }

    // 5. DELETAR PERSONAGEM (DELETE /api/characters/1)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!characterRepo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        characterRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // 6. IMPORTAR POR NOME (POST /api/characters/import?name=Thanos)
    @PostMapping("/import")
    public ResponseEntity<?> importFromMarvel(@RequestParam String name) {
        try {
            List<Character> imported = marvelImportService.importByName(name);
            if (imported.isEmpty()) {
                return ResponseEntity.status(404)
                        .body(Map.of("message", "Nenhum personagem Marvel novo encontrado para: " + name));
            }
            return ResponseEntity.ok(imported);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Falha ao importar da API: " + e.getMessage()));
        }
    }

    // 7. IMPORTAR TODOS OS PERSONAGENS MARVEL DE UMA VEZ (POST /api/characters/import/all)
    @PostMapping("/import/all")
    public ResponseEntity<?> importAllFromMarvel() {
        try {
            return ResponseEntity.ok(marvelImportService.importAllMarvelCharacters());
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Falha na importação em massa: " + e.getMessage()));
        }
    }

    // 8. GERAR SPRITES PARA PERSONAGENS JÁ CADASTRADOS QUE ESTÃO SEM SPRITE (POST /api/characters/sprites/sync)
    @PostMapping("/sprites/sync")
    public ResponseEntity<?> syncMissingSprites() {
        try {
            int updated = marvelImportService.fillMissingSprites();
            return ResponseEntity.ok(Map.of("spritesGerados", updated));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Falha ao sincronizar sprites: " + e.getMessage()));
        }
    }

    // 9. IMPORTAR BASE ESTENDIDA DA MARVEL DATABASE (POST /api/characters/import/wiki?limit=300)
    @PostMapping("/import/wiki")
    public ResponseEntity<?> importFromMarvelWiki(@RequestParam(defaultValue = "250") int limit) {
        try {
            int safeLimit = Math.min(Math.max(limit, 1), 1000);
            return ResponseEntity.ok(marvelImportService.importFromMarvelWiki(safeLimit));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Falha ao importar da Marvel Wiki: " + e.getMessage()));
        }
    }
}