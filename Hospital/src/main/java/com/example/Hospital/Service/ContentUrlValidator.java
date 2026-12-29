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
        return requireVideoUrl(value, label, null);
    }

  // Hosted upload, YouTube, or external https .mp4.
    public static String requireVideoUrl(String value, String label, String hostedMediaBaseUrl) {
        String trimmed = value == null ? "" : value.trim();
        if (isHostedMedia(trimmed, hostedMediaBaseUrl)) {
            String path = pathLower(trimmed);
            if (!path.endsWith(".mp4")) {
                throw bad(label + " must point to an uploaded .mp4 video");
            }
            return trimmed;
        }
        URI uri = parseHttps(trimmed, label);

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);

        boolean youtube = YOUTUBE_HOSTS.contains(host);
        boolean mp4 = path.endsWith(".mp4");
        if (!youtube && !mp4) {
            throw bad(label + " must be a YouTube link, an uploaded video, or an https link to an .mp4 file");
        }
        return trimmed;
    }

    public static String requirePosterUrl(String value, String label, String hostedMediaBaseUrl) {
        String trimmed = value == null ? "" : value.trim();
        if (isHostedMedia(trimmed, hostedMediaBaseUrl)) {
            return trimmed;
        }
        return requireHttpsUrl(value, label);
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

    private static boolean isHostedMedia(String url, String hostedMediaBaseUrl) {
        if (hostedMediaBaseUrl == null || hostedMediaBaseUrl.isBlank()) {
            return false;
        }
        String base = hostedMediaBaseUrl.endsWith("/")
                ? hostedMediaBaseUrl.substring(0, hostedMediaBaseUrl.length() - 1)
                : hostedMediaBaseUrl;
        return url.equals(base) || url.startsWith(base + "/");
    }

    private static String pathLower(String url) {
        try {
            URI uri = new URI(url);
            return uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
        } catch (URISyntaxException e) {
            return "";
        }
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}