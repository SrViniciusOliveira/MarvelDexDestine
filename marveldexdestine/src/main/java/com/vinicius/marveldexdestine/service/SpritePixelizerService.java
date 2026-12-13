package com.vinicius.marveldexdestine.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

@Service
public class SpritePixelizerService {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/png", "image/jpeg", "image/webp");
    private final Path uploadDir = Paths.get("uploads/sprites").toAbsolutePath().normalize();

    public SpritePixelizerService() throws IOException {
        Files.createDirectories(uploadDir);
    }

    public String convertToPixelSprite(MultipartFile file, String heroSlug) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("O arquivo de imagem está vazio.");
        }
        if (file.getContentType() == null || !ALLOWED_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Formato inválido! Envie apenas PNG, JPG ou WEBP.");
        }

        BufferedImage original = ImageIO.read(file.getInputStream());
        if (original == null) {
            throw new IllegalArgumentException("Arquivo corrompido ou não é uma imagem válida.");
        }
        return processAndSave(original, heroSlug);
    }

    public String pixelizeFromBytes(byte[] imageBytes, String variantName) throws IOException {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("Os bytes da imagem estão vazios.");
        }
        try (var inputStream = new ByteArrayInputStream(imageBytes)) {
            BufferedImage original = ImageIO.read(inputStream);
            if (original == null) {
                throw new IllegalArgumentException("Não foi possível decodificar a imagem baixada.");
            }
            return processAndSave(original, variantName);
        }
    }

    private String processAndSave(BufferedImage original, String slug) throws IOException {
        int targetSize = 64;
        BufferedImage pixelSprite = new BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB);

        Graphics2D g2d = pixelSprite.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g2d.drawImage(original, 0, 0, targetSize, targetSize, null);
        g2d.dispose();

        String safeSlug = slug.toLowerCase().replaceAll("[^a-z0-9]", "_");
        String fileName = safeSlug + "_" + UUID.randomUUID().toString().substring(0, 6) + ".png";
        Path destination = uploadDir.resolve(fileName).normalize();

        if (!destination.startsWith(uploadDir)) {
            throw new SecurityException("Tentativa de gravação fora do diretório permitido.");
        }

        ImageIO.write(pixelSprite, "png", destination.toFile());
        return "/sprites/" + fileName;
    }
}