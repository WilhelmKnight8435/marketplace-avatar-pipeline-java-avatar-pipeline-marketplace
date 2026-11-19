package com.example.avatar;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class AvatarPipelineServiceTest {
    public static void main(String[] args) {
        AvatarPipelineService service = new AvatarPipelineService(null);
        try {
            service.publish(new AvatarAsset("seller-42", Path.of("avatar.gif"), "avatar.gif", "image/gif"));
            throw new AssertionError("GIF avatars must be rejected before upload");
        } catch (IllegalArgumentException expected) {
            if (!expected.getMessage().contains("JPEG or PNG")) throw new AssertionError(expected);
        } catch (Exception unexpected) {
            throw new AssertionError(unexpected);
        }
        try {
            Path transparentPng = Files.createTempFile("avatar-transparent-", ".png");
            BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, new Color(0, 0, 0, 0).getRGB());
            ImageIO.write(image, "png", transparentPng.toFile());
            try {
                service.publish(new AvatarAsset("seller-42", transparentPng, "avatar.png", "image/png"));
                throw new AssertionError("transparent PNG avatars must be rejected before upload");
            } catch (IllegalArgumentException expected) {
                if (!expected.getMessage().contains("transparent PNG")) throw new AssertionError(expected);
            } finally {
                Files.deleteIfExists(transparentPng);
            }
        } catch (Exception unexpected) {
            throw new AssertionError(unexpected);
        }
        System.out.println("avatar policy test passed");
    }
}
