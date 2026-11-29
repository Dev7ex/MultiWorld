package com.dev7ex.multiworld.api.updater;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * @author Dev7ex
 * @since 29.11.2026
 */
public class UpdateChecker {

    private final String repository;
    private final String currentVersion;

    public UpdateChecker(@NotNull final String repository, @NotNull final String currentVersion) {
        this.repository = repository;
        this.currentVersion = currentVersion;
    }

    public @NotNull CompletableFuture<UpdateResult> check() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                final String latestVersion = this.fetchLatestVersion();
                final int comparison = this.compareVersions(this.currentVersion, latestVersion);

                final UpdateStatus status = switch (Integer.signum(comparison)) {
                    case -1 -> UpdateStatus.UPDATE_AVAILABLE;
                    case 1 -> UpdateStatus.DEVELOPMENT_BUILD;
                    default -> UpdateStatus.UP_TO_DATE;
                };

                return new UpdateResult(this.currentVersion, latestVersion, status);

            } catch (final IOException exception) {
                throw new CompletionException(exception);
            }
        });
    }

    private @NotNull String fetchLatestVersion() throws IOException {
        final URI uri = URI.create("https://api.github.com/repos/" + this.repository + "/releases/latest");
        final HttpURLConnection connection = (HttpURLConnection) uri.toURL().openConnection();

        connection.setRequestMethod("GET");
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        connection.setRequestProperty("User-Agent", "MultiWorld");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);

        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Unexpected HTTP status: " + connection.getResponseCode());
            }

            try (final InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                final JsonObject object = JsonParser.parseReader(reader).getAsJsonObject();

                return object.get("tag_name").getAsString();
            }

        } finally {
            connection.disconnect();
        }
    }

    private int compareVersions(@NotNull final String currentVersion, @NotNull final String latestVersion) {
        final String[] currentParts = this.normalize(currentVersion).split("\\.");
        final String[] latestParts = this.normalize(latestVersion).split("\\.");

        for (int index = 0; index < Math.max(currentParts.length, latestParts.length); index++) {
            final int currentPart = (index < currentParts.length) ? Integer.parseInt(currentParts[index]) : 0;
            final int latestPart = (index < latestParts.length) ? Integer.parseInt(latestParts[index]) : 0;

            final int comparison = Integer.compare(currentPart, latestPart);

            if (comparison != 0) {
                return comparison;
            }
        }

        return 0;
    }

    private @NotNull String normalize(@NotNull final String version) {
        return version.replaceFirst("^[vV]", "")
                .replace("-SNAPSHOT", "");
    }

}