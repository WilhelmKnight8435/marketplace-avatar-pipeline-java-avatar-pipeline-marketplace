package com.example.avatar;

import java.nio.file.Files;
import java.nio.file.Path;

public final class AvatarPipelineExample {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("usage: AvatarPipelineExample <seller-id> <image-file>");
        Path file = Path.of(args[1]);
        String contentType = Files.probeContentType(file);
        String key = System.getenv("INFRAI_API_KEY");
        String result = new AvatarPipelineService(new InfraiHttpClient(key))
                .publish(new AvatarAsset(args[0], file, file.getFileName().toString(), contentType));
        System.out.println(result);
    }
}
