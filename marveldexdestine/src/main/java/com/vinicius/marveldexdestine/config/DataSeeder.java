package com.vinicius.marveldexdestine.config;

import com.vinicius.marveldexdestine.model.AlignmentType;
import com.vinicius.marveldexdestine.model.Character;
import com.vinicius.marveldexdestine.model.CharacterVariant;
import com.vinicius.marveldexdestine.repository.CharacterRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Executa automaticamente na inicialização do Spring Boot para popular
 * o PostgreSQL com os personagens principais caso o banco ainda esteja vazio.
 */
@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner initDatabase(CharacterRepository repository) {
        return args -> {
            // Segurança contra duplicação: só insere se a tabela estiver vazia
            if (repository.count() > 0) return;

            // 1. DOUTOR DESTINO (Foco de Vingadores: Doomsday)
            Character doom = new Character();
            doom.setName("Doctor Doom");
            doom.setCivilianName("Victor von Doom");
            doom.setAlignment(AlignmentType.VILLAIN);
            doom.setFirstAppearance("Fantastic Four #5 (1962)");
            doom.setBio("Monarca da Latvéria, gênio científico supremo e mestre das artes místicas.");

            CharacterVariant doomClassic = new CharacterVariant();
            doomClassic.setVariantName("Doctor Doom (Clássico)");
            doomClassic.setUniverse("Earth-616");
            doomClassic.setDefault(true);
            doomClassic.setPrimaryShellHex("#1E5631");   // Verde Latvéria
            doomClassic.setSecondaryShellHex("#B0B7BC"); // Prata
            doomClassic.setIntelligence(6); doomClassic.setStrength(4); doomClassic.setSpeed(3);
            doomClassic.setDurability(6); doomClassic.setEnergyProjection(6); doomClassic.setFightingSkills(4);

            CharacterVariant godDoom = new CharacterVariant();
            godDoom.setVariantName("God Emperor Doom (Secret Wars / Doomsday)");
            godDoom.setUniverse("Earth-15513");
            godDoom.setDefault(false);
            godDoom.setPrimaryShellHex("#F5F5F5");   // Branco Divino
            godDoom.setSecondaryShellHex("#D4AF37"); // Dourado Imperial
            godDoom.setIntelligence(7); godDoom.setStrength(7); godDoom.setSpeed(7);
            godDoom.setDurability(7); godDoom.setEnergyProjection(7); godDoom.setFightingSkills(5);

            CharacterVariant infamousIronMan = new CharacterVariant();
            infamousIronMan.setVariantName("Infamous Iron Man");
            infamousIronMan.setUniverse("Earth-616");
            infamousIronMan.setDefault(false);
            infamousIronMan.setPrimaryShellHex("#3A4D39");   // Verde Escuro Fosco
            infamousIronMan.setSecondaryShellHex("#00E5FF"); // Azul Reator Arc
            infamousIronMan.setIntelligence(6); infamousIronMan.setStrength(6); infamousIronMan.setSpeed(5);
            infamousIronMan.setDurability(6); infamousIronMan.setEnergyProjection(6); infamousIronMan.setFightingSkills(4);

            doom.addVariant(doomClassic);
            doom.addVariant(godDoom);
            doom.addVariant(infamousIronMan);

            // 2. HOMEM DE FERRO
            Character ironMan = new Character();
            ironMan.setName("Iron Man");
            ironMan.setCivilianName("Tony Stark");
            ironMan.setAlignment(AlignmentType.HERO);
            ironMan.setFirstAppearance("Tales of Suspense #39 (1963)");
            ironMan.setBio("Gênio, bilionário, filantropo e criador das armaduras de combate mais avançadas da Terra.");

            CharacterVariant mark4 = new CharacterVariant();
            mark4.setVariantName("Model 4 (Clássica HQ)");
            mark4.setUniverse("Earth-616");
            mark4.setDefault(true);
            mark4.setPrimaryShellHex("#B71C1C");   // Vermelho Stark
            mark4.setSecondaryShellHex("#FFD600"); // Ouro
            mark4.setIntelligence(6); mark4.setStrength(6); mark4.setSpeed(5);
            mark4.setDurability(6); mark4.setEnergyProjection(6); mark4.setFightingSkills(4);

            ironMan.addVariant(mark4);

            // 3. HOMEM-ARANHA
            Character spiderMan = new Character();
            spiderMan.setName("Spider-Man");
            spiderMan.setCivilianName("Peter Parker");
            spiderMan.setAlignment(AlignmentType.HERO);
            spiderMan.setFirstAppearance("Amazing Fantasy #15 (1962)");
            spiderMan.setBio("Picado por uma aranha radioativa, protege Nova York equilibrando humor e responsabilidade.");

            CharacterVariant classicSuit = new CharacterVariant();
            classicSuit.setVariantName("Traje Clássico Vermelho e Azul");
            classicSuit.setUniverse("Earth-616");
            classicSuit.setDefault(true);
            classicSuit.setPrimaryShellHex("#D32F2F");   // Vermelho Aranha
            classicSuit.setSecondaryShellHex("#1565C0"); // Azul Clássico
            classicSuit.setIntelligence(4); classicSuit.setStrength(4); classicSuit.setSpeed(3);
            classicSuit.setDurability(3); classicSuit.setEnergyProjection(1); classicSuit.setFightingSkills(4);

            CharacterVariant symbioteSuit = new CharacterVariant();
            symbioteSuit.setVariantName("Traje Simbionte (Secret Wars)");
            symbioteSuit.setUniverse("Earth-616");
            symbioteSuit.setDefault(false);
            symbioteSuit.setPrimaryShellHex("#121212");   // Preto Simbionte
            symbioteSuit.setSecondaryShellHex("#FFFFFF"); // Branco Aranha
            symbioteSuit.setIntelligence(4); symbioteSuit.setStrength(5); symbioteSuit.setSpeed(4);
            symbioteSuit.setDurability(4); symbioteSuit.setEnergyProjection(1); symbioteSuit.setFightingSkills(4);

            spiderMan.addVariant(classicSuit);
            spiderMan.addVariant(symbioteSuit);

            repository.save(doom);
            repository.save(ironMan);
            repository.save(spiderMan);
            System.out.println(">>> Marvel-Dex: Heróis iniciais salvos no PostgreSQL com sucesso!");
        };
    }
}