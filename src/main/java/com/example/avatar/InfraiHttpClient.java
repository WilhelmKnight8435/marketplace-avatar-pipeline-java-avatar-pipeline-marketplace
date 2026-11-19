package com.example.avatar;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiHttpClient {
    private static final String BASE_URL = "https://api.infrai.cc/v1";
    private static final String SMART_CROP_CAPABILITY = "image.smart_crop";
    private static final Pattern OK = Pattern.compile("\\\"ok\\\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR_CODE = Pattern.compile("\\\"code\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private final HttpClient http = HttpClient.newHttpClient();
    private final String key;

    public InfraiHttpClient(String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
        this.key = key;
    }

    public String upload(Path file, String filename, String requestKey) throws IOException, InterruptedException {
        String boundary = "AvatarBoundary" + requestKey;
        ByteArrayOutputStream multipart = new ByteArrayOutputStream();
        multipart.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"filename\"\r\n\r\n" + filename + "\r\n"
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename + "\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        multipart.write(Files.readAllBytes(file));
        multipart.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return request("POST", "/image/upload", multipart.toByteArray(), "multipart/form-data; boundary=" + boundary, requestKey);
    }

    public String smartCrop(String image, String requestKey) throws IOException, InterruptedException {
        return request("POST", "/image/smart_crop", ("{\"image\":\"" + quote(image) + "\",\"aspect\":\"1:1\"}").getBytes(StandardCharsets.UTF_8), "application/json", requestKey);
    }

    public String resize(String image, String requestKey) throws IOException, InterruptedException {
        String json = "{\"image\":\"" + quote(image) + "\",\"width\":512,\"height\":512,\"fit\":\"cover\",\"enlarge\":false,\"format\":\"webp\",\"store\":true}";
        return request("POST", "/image/resize", json.getBytes(StandardCharsets.UTF_8), "application/json", requestKey);
    }

    public String updateUser(String userId, String image, String requestKey) throws IOException, InterruptedException {
        return request("PATCH", "/auth/user/update/" + userId, ("{\"metadata\":{\"avatar\":\"" + quote(image) + "\"}}").getBytes(StandardCharsets.UTF_8), "application/json", requestKey);
    }

    private String request(String method, String path, byte[] body, String contentType, String requestKey) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(BASE_URL + path)).timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + key).header("Content-Type", contentType)
                    .header("Idempotency-Key", requestKey).method(method, HttpRequest.BodyPublishers.ofByteArray(body)).build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            Matcher ok = OK.matcher(envelope);
            boolean accepted = ok.find() && "true".equals(ok.group(1));
            if (response.statusCode() == 429 && attempt < 3) {
                String retryAfter = response.headers().firstValue("Retry-After").orElse("");
                long wait = retryAfter.matches("\\d+") ? Long.parseLong(retryAfter) * 1000L : 1000L * (1L << attempt);
                Thread.sleep(wait);
                continue;
            }
            if (!accepted) {
                Matcher code = ERROR_CODE.matcher(envelope);
                throw new IllegalStateException("Infrai business error: " + (code.find() ? code.group(1) : "unknown"));
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport response: " + response.statusCode());
            return envelope;
        }
        throw new IOException("request retry limit reached");
    }

    private static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
