package com.example.Hospital.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;

@Component
public class DepartmentPhotoStorage {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9._-]+$");

    private final Path storageDir;
    private final String baseUrl;

    public DepartmentPhotoStorage(
            @Value("${DEPARTMENT_PHOTO_DIR:/var/lib/srishti/uploads/departments}") String dir,
            @Value("${DEPARTMENT_PHOTO_BASE_URL:https://api.srishtihospital.in/api/uploads/departments}") String baseUrl) throws IOException {
        this.storageDir = Paths.get(dir).toAbsolutePath().normalize();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        Files.createDirectories(this.storageDir);
    }

    /** Validates and saves the image. Returns the new filename. */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty image");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds 5 MB");
        }
        String ext = detectExtension(file);
        String filename = "department-" + UUID.randomUUID() + "." + ext;
        Path target = storageDir.resolve(filename).normalize();
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Image storage failed");
        }
        return filename;
    }

    public String publicUrl(String filename) {
        return baseUrl + "/" + filename;
    }

    /** Deletes the file only if the URL belongs to this backend's own storage. */
    public void deleteIfManaged(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(baseUrl + "/")) return;
        String filename = imageUrl.substring(baseUrl.length() + 1);
        if (!SAFE_NAME.matcher(filename).matches()) return;
        try {
            Files.deleteIfExists(storageDir.resolve(filename).normalize());
        } catch (IOException ignored) { }
    }

    /** Used by the public GET endpoint. */
    public Resource load(String filename) {
        if (!SAFE_NAME.matcher(filename).matches() || filename.contains("..")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        try {
            Path path = storageDir.resolve(filename).normalize();
            if (!path.startsWith(storageDir) || !Files.isRegularFile(path)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return new UrlResource(path.toUri());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    // Reads the first bytes to find the real type: JPEG, PNG or WebP
    private String detectExtension(MultipartFile file) {
        byte[] h = new byte[12];
        try (InputStream in = file.getInputStream()) {
            if (in.readNBytes(h, 0, 12) < 12) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
        }
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        if ((h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return "png";
        if (h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported image format");
    }
}