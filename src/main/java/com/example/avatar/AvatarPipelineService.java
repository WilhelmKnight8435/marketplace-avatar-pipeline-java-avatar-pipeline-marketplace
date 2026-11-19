package com.example.avatar;

import java.io.IOException;
import java.io.InputStream;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.util.UUID;
import javax.imageio.ImageIO;

public final class AvatarPipelineService {
    private final InfraiHttpClient client;

    public AvatarPipelineService(InfraiHttpClient client) { this.client = client; }

    public String publish(AvatarAsset asset) throws IOException, InterruptedException {
        if (!asset.contentType().equals("image/jpeg") && !asset.contentType().equals("image/png")) {
            throw new IllegalArgumentException("seller avatar must be JPEG or PNG");
        }
        if (asset.contentType().equals("image/png") && hasTransparency(asset.file())) {
            throw new IllegalArgumentException("transparent PNG avatars are not supported");
        }
        String requestKey = UUID.randomUUID().toString();
        String uploaded = client.upload(asset.file(), asset.filename(), requestKey);
        String cropped = client.smartCrop(uploaded, requestKey);
        String resized = client.resize(cropped, requestKey);
        client.updateUser(asset.sellerId(), resized, requestKey);
        return resized;
    }

    private static boolean hasTransparency(java.nio.file.Path file) throws IOException {
        BufferedImage image;
        try (InputStream input = Files.newInputStream(file)) {
            image = ImageIO.read(input);
        }
        if (image == null) throw new IOException("unable to decode PNG avatar");
        if (!image.getColorModel().hasAlpha()) return false;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0xFF) return true;
            }
        }
        return false;
    }
}
