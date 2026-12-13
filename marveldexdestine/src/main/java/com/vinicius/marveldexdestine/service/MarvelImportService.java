package com.vinicius.marveldexdestine.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.vinicius.marveldexdestine.model.AlignmentType;
import com.vinicius.marveldexdestine.model.Character;
import com.vinicius.marveldexdestine.model.CharacterVariant;
import com.vinicius.marveldexdestine.repository.CharacterRepository;
import com.vinicius.marveldexdestine.repository.CharacterVariantRepository;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@Service
public class MarvelImportService {

    private record WikiCandidate(JsonNode page, AlignmentType alignment) {}

    private static final String PUBLIC_HERO_API =
            "https://cdn.jsdelivr.net/gh/akabab/superhero-api@0.3.0/api/all.json";

    private static final String WIKIPEDIA_API =
            "https://en.wikipedia.org/w/api.php";

    private static final List<String> MARVEL_CATEGORIES = List.of(
            "Category:Marvel_Comics_superheroes",
            "Category:Marvel_Comics_supervillains",
            "Category:X-Men_characters",
            "Category:Avengers_(comics)_characters",
            "Category:Spider-Man_characters",
            "Category:Fantastic_Four_characters"
    );

    private final CharacterRepository characterRepository;
    private final CharacterVariantRepository variantRepository;
    private final SpritePixelizerService pixelizerService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public MarvelImportService(CharacterRepository characterRepository,
                               CharacterVariantRepository variantRepository,
                               SpritePixelizerService pixelizerService) {
        this.characterRepository = characterRepository;
        this.variantRepository = variantRepository;
        this.pixelizerService = pixelizerService;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .connectTimeout(Duration.ofSeconds(12))
                .build();
    }

    public int fillMissingSprites() throws Exception {
        JsonNode root = fetchAllFromApi();

        Map<String, String> imageByName = new HashMap<>();
        for (JsonNode node : root) {
            String publisher = node.path("biography").path("publisher").asText("");
            if (!publisher.toLowerCase().contains("marvel")) continue;

            String name = node.path("name").asText("").trim().toLowerCase();
            String imgUrl = node.path("images").path("md").asText("");
            if (!name.isBlank() && !imgUrl.isBlank()) {
                imageByName.putIfAbsent(name, imgUrl);
            }
        }

        List<Character> allChars = characterRepository.findAll();
        int updatedCount = 0;

        for (Character character : allChars) {
            for (CharacterVariant variant : character.getVariants()) {
                if (variant.getPixelSpriteUrl() != null && !variant.getPixelSpriteUrl().isBlank()) {
                    continue;
                }

                String imageUrl = resolveImageUrlForVariant(character.getName(), variant.getVariantName(), imageByName);
                if (imageUrl != null) {
                    String spritePath = downloadAndPixelize(imageUrl, variant.getVariantName());
                    if (spritePath != null) {
                        variant.setPixelSpriteUrl(spritePath);
                        variantRepository.save(variant);
                        updatedCount++;
                    }
                }
            }
        }
        return updatedCount;
    }

    public Map<String, Object> importAllMarvelCharacters() throws Exception {
        JsonNode root = fetchAllFromApi();

        Set<String> existingNames = characterRepository.findAll().stream()
                .map(c -> c.getName().trim().toLowerCase())
                .collect(Collectors.toSet());

        List<JsonNode> marvelNodes = new ArrayList<>();
        for (JsonNode node : root) {
            String publisher = node.path("biography").path("publisher").asText("");
            String heroName = node.path("name").asText("").trim();

            if (!publisher.toLowerCase().contains("marvel") || heroName.isBlank()) continue;
            if (existingNames.contains(heroName.toLowerCase())) continue;

            existingNames.add(heroName.toLowerCase());
            marvelNodes.add(node);
        }

        List<Character> builtCharacters = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Future<Character>> futures = new ArrayList<>();
            for (JsonNode node : marvelNodes) {
                futures.add(executor.submit(() -> buildCharacterFromNode(node)));
            }
            for (Future<Character> future : futures) {
                try {
                    Character c = future.get();
                    if (c != null) builtCharacters.add(c);
                } catch (Exception ignored) {
                }
            }
        }

        int savedCount = 0;
        for (Character c : builtCharacters) {
            try {
                characterRepository.save(c);
                savedCount++;
            } catch (Exception ignored) {
            }
        }

        return Map.of(
                "novosPersonagensImportados", savedCount,
                "totalNoBanco", characterRepository.count()
        );
    }

    public Map<String, Object> importFromMarvelWiki(int maxToImport) throws Exception {
        Set<String> existingNames = characterRepository.findAll().stream()
                .map(c -> c.getName().trim().toLowerCase())
                .collect(Collectors.toSet());

        List<WikiCandidate> candidates = new ArrayList<>();

        for (String category : MARVEL_CATEGORIES) {
            if (candidates.size() >= maxToImport) break;

            AlignmentType defaultAlignment = category.contains("supervillains")
                    ? AlignmentType.VILLAIN
                    : AlignmentType.HERO;

            String continueToken = null;
            while (candidates.size() < maxToImport) {
                StringBuilder url = new StringBuilder(WIKIPEDIA_API)
                        .append("?action=query&generator=categorymembers")
                        .append("&gcmtitle=").append(URLEncoder.encode(category, StandardCharsets.UTF_8))
                        .append("&gcmnamespace=0&gcmlimit=50")
                        .append("&prop=pageimages%7Cextracts")
                        .append("&pithumbsize=300")
                        .append("&exintro=1&explaintext=1&exchars=240")
                        .append("&format=json");

                if (continueToken != null) {
                    url.append("&gcmcontinue=").append(URLEncoder.encode(continueToken, StandardCharsets.UTF_8));
                }

                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(url.toString()))
                        .header("User-Agent", "MarvelDexDoomsday/1.0 (educational project)")
                        .timeout(Duration.ofSeconds(20))
                        .GET()
                        .build();

                HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200 || !res.body().trim().startsWith("{")) {
                    break;
                }

                JsonNode root = objectMapper.readTree(res.body());
                JsonNode pages = root.path("query").path("pages");

                if (pages.isObject()) {
                    for (JsonNode page : pages) {
                        String rawTitle = page.path("title").asText("").trim();
                        String thumbUrl = page.path("thumbnail").path("source").asText("");

                        if (rawTitle.isBlank() || thumbUrl.isBlank()) continue;
                        if (rawTitle.startsWith("List of") || (rawTitle.contains("(comics)") && rawTitle.contains("team"))) continue;

                        String cleanName = rawTitle
                                .replace("(Marvel Comics)", "")
                                .replace("(character)", "")
                                .replace("(comics)", "")
                                .trim();

                        if (cleanName.isBlank() || existingNames.contains(cleanName.toLowerCase())) continue;

                        existingNames.add(cleanName.toLowerCase());
                        candidates.add(new WikiCandidate(page, defaultAlignment));
                        if (candidates.size() >= maxToImport) break;
                    }
                }

                JsonNode nextCont = root.path("continue").path("gcmcontinue");
                if (nextCont.isMissingNode() || nextCont.asText("").isBlank()) {
                    break;
                }
                continueToken = nextCont.asText();
            }
        }

        List<Character> built = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(6)) {
            List<Future<Character>> futures = new ArrayList<>();
            for (WikiCandidate item : candidates) {
                futures.add(executor.submit(() -> buildCharacterFromWikiPage(item.page(), item.alignment())));
            }
            for (Future<Character> f : futures) {
                try {
                    Character c = f.get();
                    if (c != null) built.add(c);
                } catch (Exception ignored) {
                }
            }
        }

        int savedCount = 0;
        for (Character c : built) {
            try {
                characterRepository.save(c);
                savedCount++;
            } catch (Exception ignored) {
            }
        }

        return Map.of(
                "fonte", "Wikipedia Marvel Categories",
                "novosImportados", savedCount,
                "totalNoBanco", characterRepository.count()
        );
    }

    private Character buildCharacterFromWikiPage(JsonNode page, AlignmentType alignment) {
        String rawTitle = page.path("title").asText("").trim();
        String cleanName = truncate(
                rawTitle.replace("(Marvel Comics)", "")
                        .replace("(character)", "")
                        .replace("(comics)", "")
                        .trim(),
                240
        );

        Character character = new Character();
        character.setName(cleanName);
        character.setCivilianName(cleanName);
        character.setFirstAppearance("Marvel Comics");
        character.setAlignment(alignment);

        String extract = page.path("extract").asText("").trim();
        String bio = extract.isBlank()
                ? cleanName + " — Registro catalogado da base estendida Marvel-Dex."
                : extract;
        character.setBio(truncate(bio, 240));

        CharacterVariant variant = new CharacterVariant();
        variant.setVariantName(truncate(cleanName + " (Earth-616)", 240));
        variant.setUniverse("Earth-616");
        variant.setDefault(true);

        int baseStat = (alignment == AlignmentType.VILLAIN) ? 4 : 3;
        int hash = Math.abs(cleanName.hashCode());
        variant.setIntelligence(Math.min(7, baseStat + (hash % 3)));
        variant.setStrength(Math.min(7, baseStat + ((hash / 3) % 3)));
        variant.setSpeed(Math.min(7, baseStat + ((hash / 7) % 3)));
        variant.setDurability(Math.min(7, baseStat + ((hash / 11) % 3)));
        variant.setEnergyProjection(Math.min(7, baseStat + ((hash / 13) % 3)));
        variant.setFightingSkills(Math.min(7, baseStat + ((hash / 17) % 3)));

        String[] colors = defaultColorsFor(alignment);
        variant.setPrimaryShellHex(colors[0]);
        variant.setSecondaryShellHex(colors[1]);

        String thumbUrl = page.path("thumbnail").path("source").asText("");
        if (!thumbUrl.isBlank()) {
            String spritePath = downloadAndPixelize(thumbUrl, cleanName);
            variant.setPixelSpriteUrl(spritePath);
        }

        variant.setCharacter(character);
        character.setVariants(List.of(variant));
        return character;
    }

    public List<Character> importByName(String queryName) throws Exception {
        JsonNode root = fetchAllFromApi();
        List<Character> imported = new ArrayList<>();
        String search = queryName.trim().toLowerCase();

        for (JsonNode node : root) {
            String publisher = node.path("biography").path("publisher").asText("");
            String heroName = node.path("name").asText("");

            if (!publisher.toLowerCase().contains("marvel")) continue;
            if (!heroName.toLowerCase().contains(search)) continue;

            boolean exists = characterRepository.findAll().stream()
                    .anyMatch(c -> c.getName().equalsIgnoreCase(heroName));
            if (exists) continue;

            Character character = buildCharacterFromNode(node);
            if (character != null) {
                imported.add(characterRepository.save(character));
            }
            if (imported.size() >= 3) break;
        }
        return imported;
    }

    private Character buildCharacterFromNode(JsonNode node) {
        String heroName = truncate(node.path("name").asText("").trim(), 240);
        Character character = new Character();
        character.setName(heroName);

        String fullName = node.path("biography").path("fullName").asText("");
        character.setCivilianName(truncate(fullName.isBlank() ? heroName : fullName, 240));

        String firstApp = node.path("biography").path("firstAppearance").asText("Marvel Comics");
        character.setFirstAppearance(truncate(firstApp.equals("-") || firstApp.isBlank() ? "Marvel Comics" : firstApp, 240));

        String alignmentStr = node.path("biography").path("alignment").asText("good");
        AlignmentType alignment = mapAlignment(alignmentStr);
        character.setAlignment(alignment);

        String occupation = node.path("work").path("occupation").asText("");
        String base = node.path("work").path("base").asText("");
        character.setBio(truncate(buildBio(heroName, occupation, base), 240));

        CharacterVariant variant = new CharacterVariant();
        variant.setVariantName(truncate(heroName + " (Earth-616)", 240));
        variant.setUniverse("Earth-616");
        variant.setDefault(true);

        JsonNode stats = node.path("powerstats");
        variant.setIntelligence(scaleTo7(stats.path("intelligence").asInt(50)));
        variant.setStrength(scaleTo7(stats.path("strength").asInt(50)));
        variant.setSpeed(scaleTo7(stats.path("speed").asInt(50)));
        variant.setDurability(scaleTo7(stats.path("durability").asInt(50)));
        variant.setEnergyProjection(scaleTo7(stats.path("power").asInt(50)));
        variant.setFightingSkills(scaleTo7(stats.path("combat").asInt(50)));

        String[] colors = defaultColorsFor(alignment);
        variant.setPrimaryShellHex(colors[0]);
        variant.setSecondaryShellHex(colors[1]);

        String imageUrl = node.path("images").path("md").asText("");
        if (!imageUrl.isBlank()) {
            String spritePath = downloadAndPixelize(imageUrl, heroName);
            variant.setPixelSpriteUrl(spritePath);
        }

        variant.setCharacter(character);
        character.setVariants(List.of(variant));
        return character;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() <= maxLen ? text : text.substring(0, maxLen - 3) + "...";
    }

    private String resolveImageUrlForVariant(String charName, String variantName, Map<String, String> imageByName) {
        String varLower = variantName.toLowerCase();
        String charLower = charName.toLowerCase();

        if (charLower.contains("destino") || charLower.contains("doom") || varLower.contains("god emperor")) {
            return imageByName.get("doctor doom");
        }
        if (varLower.contains("infamous iron man") || charLower.contains("homem de ferro")) {
            return imageByName.get("iron man");
        }
        if (varLower.contains("simbionte")) {
            return imageByName.get("venom");
        }
        if (charLower.contains("aranha") || charLower.contains("spider")) {
            return imageByName.get("spider-man");
        }
        if (imageByName.containsKey(charLower)) {
            return imageByName.get(charLower);
        }
        return imageByName.entrySet().stream()
                .filter(e -> e.getKey().contains(charLower) || charLower.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private String downloadAndPixelize(String imageUrl, String label) {
        try {
            HttpRequest imgReq = HttpRequest.newBuilder()
                    .uri(URI.create(imageUrl))
                    .header("User-Agent", "MarvelDexDoomsday/1.0")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<byte[]> imgRes = httpClient.send(imgReq, HttpResponse.BodyHandlers.ofByteArray());
            if (imgRes.statusCode() == 200) {
                return pixelizerService.pixelizeFromBytes(imgRes.body(), label);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private JsonNode fetchAllFromApi() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(PUBLIC_HERO_API))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return objectMapper.readTree(response.body());
    }

    private int scaleTo7(int value100) {
        if (value100 <= 0) return 1;
        return Math.min(7, Math.max(1, (int) Math.ceil((value100 / 100.0) * 7.0)));
    }

    private AlignmentType mapAlignment(String raw) {
        return switch (raw.toLowerCase()) {
            case "bad" -> AlignmentType.VILLAIN;
            case "neutral" -> AlignmentType.ANTI_HERO;
            default -> AlignmentType.HERO;
        };
    }

    private String[] defaultColorsFor(AlignmentType alignment) {
        return switch (alignment) {
            case VILLAIN -> new String[]{"#4A0E4E", "#D4AF37"};
            case ANTI_HERO -> new String[]{"#263238", "#FF5252"};
            case COSMIC_ENTITY -> new String[]{"#0D47A1", "#00E5FF"};
            default -> new String[]{"#B71C1C", "#ECEFF1"};
        };
    }

    private String buildBio(String name, String occupation, String base) {
        StringBuilder sb = new StringBuilder(name).append(" — Catalogado no banco multiversal Marvel-Dex.");
        if (!occupation.isBlank() && !occupation.equals("-")) {
            sb.append(" Ocupação: ").append(occupation).append(".");
        }
        if (!base.isBlank() && !base.equals("-")) {
            sb.append(" Base: ").append(base).append(".");
        }
        return sb.toString();
    }
}