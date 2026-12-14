package com.example.Hospital.Service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/**
 * Checks the image and video links that admins save for blogs and patient stories.
 * Every link must be a full https URL.
 */
public final class ContentUrlValidator {

    private static final int MAX_LENGTH = 500;

    private static final Set<String> YOUTUBE_HOSTS = Set.of(
            "youtube.com", "www.youtube.com", "m.youtube.com",
            "youtu.be", "www.youtube-nocookie.com");

    private ContentUrlValidator() {
    }

    // Any full https URL (used for images). Returns the trimmed value.
    public static String requireHttpsUrl(String value, String label) {
        parseHttps(value, label);
        return value.trim();
    }

    // A YouTube link, or an https link to an .mp4 file. Returns the trimmed value.
    public static String requireVideoUrl(String value, String label) {
        URI uri = parseHttps(value, label);

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);

        boolean youtube = YOUTUBE_HOSTS.contains(host);
        boolean mp4 = path.endsWith(".mp4");
        if (!youtube && !mp4) {
            throw bad(label + " must be a YouTube link or an https link to an .mp4 file");
        }
        return value.trim();
    }

    private static URI parseHttps(String value, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw bad(label + " is required");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw bad(label + " cannot exceed " + MAX_LENGTH + " characters");
        }

        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw bad(label + " is not a valid URL");
        }

        boolean https = "https".equalsIgnoreCase(uri.getScheme());
        boolean hasHost = uri.getHost() != null && !uri.getHost().isBlank();
        if (!https || !hasHost) {
            throw bad(label + " must be a full https URL");
        }
        return uri;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}