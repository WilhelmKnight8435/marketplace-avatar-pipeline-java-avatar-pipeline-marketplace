package com.example.avatar;

import java.nio.file.Path;

public record AvatarAsset(String sellerId, Path file, String filename, String contentType) {
    public AvatarAsset {
        if (sellerId == null || sellerId.isBlank() || file == null || filename == null || filename.isBlank()) {
            throw new IllegalArgumentException("sellerId, file, and filename are required");
        }
    }
}
