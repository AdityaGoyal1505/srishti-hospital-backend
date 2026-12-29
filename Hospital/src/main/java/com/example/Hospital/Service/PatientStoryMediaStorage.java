package com.example.Hospital.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Component
public class PatientStoryMediaStorage {

    private static final long MAX_POSTER_BYTES = 5L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 150L * 1024 * 1024;
    private static final Pattern SAFE_NAME = Pattern.compile("^[A-Za-z0-9._-]+$");

    private final Path storageDir;
    private final String baseUrl;

    public PatientStoryMediaStorage(
            @Value("${patient.story.media.storage-dir}") String dir,
            @Value("${patient.story.media.base-url}") String baseUrl)
            throws IOException {
        this.storageDir = Paths.get(dir).toAbsolutePath().normalize();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        Files.createDirectories(this.storageDir);
    }

    public String savePoster(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty poster image");
        }
        if (file.getSize() > MAX_POSTER_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Poster exceeds 5 MB");
        }
        String ext = detectPosterExtension(file);
        return writeFile(file, "story-poster-" + UUID.randomUUID() + "." + ext);
    }

    public String saveVideo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty video");
        }
        if (file.getSize() > MAX_VIDEO_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Video exceeds 150 MB");
        }
        if (!isMp4Container(file)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Upload an MP4 or MOV video");
        }
        return writeFile(file, "story-video-" + UUID.randomUUID() + ".mp4");
    }

    public String publicUrl(String filename) {
        return baseUrl + "/" + filename;
    }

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

    private String writeFile(MultipartFile file, String filename) {
        Path target = storageDir.resolve(filename).normalize();
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Media storage failed");
        }
        return filename;
    }

    private String detectPosterExtension(MultipartFile file) {
        byte[] h = new byte[12];
        try (InputStream in = file.getInputStream()) {
            if (in.readNBytes(h, 0, 12) < 12) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid image");
        }
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if ((h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') {
            return "png";
        }
        if (h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported image format");
    }

    private boolean isMp4Container(MultipartFile file) {
        byte[] h = new byte[12];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(h, 0, 12);
            if (read < 8) {
                return false;
            }
        } catch (IOException e) {
            return false;
        }
        return h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
    }
}