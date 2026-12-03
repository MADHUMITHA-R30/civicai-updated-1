package com.civicai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024;

    @Value("${civicai.app.uploadDir:uploads}")
    private String uploadDir;

    @Value("${SUPABASE_URL:}")
    private String supabaseUrl;

    @Value("${SUPABASE_SERVICE_ROLE_KEY:}")
    private String supabaseServiceKey;

    @Value("${SUPABASE_BUCKET:civicai-media}")
    private String supabaseBucket;

    @Value("${SUPABASE_PUBLIC_BASE_URL:}")
    private String supabasePublicBaseUrl;

    @Value("${civicai.storage.requireRemote:false}")
    private boolean requireRemoteStorage;

    private final RestTemplate restTemplate = new RestTemplate();

    public String saveBase64Image(String base64Content, String prefix) {
        if (base64Content == null || base64Content.trim().isEmpty()) return null;

        try {
            String encoded = base64Content.trim();
            String declaredMime = "";
            if (encoded.startsWith("data:")) {
                int comma = encoded.indexOf(',');
                if (comma < 0) throw new IllegalArgumentException("Invalid image data URL.");
                String metadata = encoded.substring(5, comma);
                declaredMime = metadata.split(";")[0].toLowerCase();
                encoded = encoded.substring(comma + 1);
            }

            byte[] bytes = Base64.getDecoder().decode(encoded);
            if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
                throw new IllegalArgumentException("Image must be between 1 byte and 5 MB.");
            }

            String mime = detectMime(bytes);
            if (mime == null || (!declaredMime.isEmpty() && !declaredMime.equals(mime))) {
                throw new IllegalArgumentException("Only valid JPEG, PNG or WebP images are accepted.");
            }
            String extension = mime.equals("image/jpeg") ? "jpg" : mime.equals("image/png") ? "png" : "webp";
            String safePrefix = (prefix == null ? "image" : prefix).replaceAll("[^A-Za-z0-9_-]", "_");
            String filename = safePrefix + "_" + UUID.randomUUID() + "." + extension;

            if (hasSupabaseConfiguration()) {
                return saveToSupabase(filename, bytes, mime);
            }
            if (requireRemoteStorage) {
                throw new IllegalStateException("Persistent photo storage is required. Configure SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY and SUPABASE_PUBLIC_BASE_URL.");
            }

            Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            Path destination = directory.resolve(filename).normalize();
            if (!destination.startsWith(directory)) throw new IllegalArgumentException("Invalid upload path.");
            Files.write(destination, bytes);
            return "/uploads/" + filename;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to store uploaded image.", e);
        }
    }

    private boolean hasSupabaseConfiguration() {
        return !supabaseUrl.isBlank() && !supabaseServiceKey.isBlank()
                && !supabasePublicBaseUrl.isBlank() && !supabaseBucket.isBlank();
    }

    private String saveToSupabase(String filename, byte[] bytes, String mime) {
        String base = supabaseUrl.replaceAll("/+$", "");
        String objectUrl = base + "/storage/v1/object/" + supabaseBucket + "/" + filename;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(mime));
        headers.set("apikey", supabaseServiceKey);
        headers.setBearerAuth(supabaseServiceKey);
        headers.set("x-upsert", "false");
        restTemplate.postForEntity(objectUrl, new HttpEntity<>(bytes, headers), String.class);
        return supabasePublicBaseUrl.replaceAll("/+$", "") + "/storage/v1/object/public/" + supabaseBucket + "/" + filename;
    }

    private String detectMime(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) return "image/jpeg";
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47) return "image/png";
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') return "image/webp";
        return null;
    }
}
