package com.local.qingyuime.model;

import java.util.Collections;
import java.util.List;

/** A downloadable voice or translation model described by the local catalog. */
public final class OfflineModel {
    public enum Kind {
        VOICE,
        TRANSLATION,
        PACK
    }

    public enum Tier {
        SMALL,
        MEDIUM,
        LARGE
    }

    public static final class FileSpec {
        public final String relativePath;
        public final String url;
        public final String fallbackUrl;
        public final long bytes;

        public FileSpec(String relativePath, String url, String fallbackUrl, long bytes) {
            this.relativePath = relativePath;
            this.url = url;
            this.fallbackUrl = fallbackUrl;
            this.bytes = bytes;
        }
    }

    public final String id;
    public final Kind kind;
    public final Tier tier;
    public final String language;
    public final String title;
    public final String subtitle;
    public final long bytes;
    public final boolean bundled;
    public final boolean experimental;
    public final String zipUrl;
    public final String zipFallbackUrl;
    public final List<FileSpec> files;
    public final String sha256;

    public OfflineModel(String id, Kind kind, Tier tier, String language,
                        String title, String subtitle, long bytes, boolean bundled,
                        boolean experimental, String zipUrl, String zipFallbackUrl,
                        List<FileSpec> files) {
        this(id, kind, tier, language, title, subtitle, bytes, bundled,
                experimental, zipUrl, zipFallbackUrl, files, null);
    }

    public OfflineModel(String id, Kind kind, Tier tier, String language,
                        String title, String subtitle, long bytes, boolean bundled,
                        boolean experimental, String zipUrl, String zipFallbackUrl,
                        List<FileSpec> files, String sha256) {
        this.id = id;
        this.kind = kind;
        this.tier = tier;
        this.language = language;
        this.title = title;
        this.subtitle = subtitle;
        this.bytes = bytes;
        this.bundled = bundled;
        this.experimental = experimental;
        this.zipUrl = zipUrl;
        this.zipFallbackUrl = zipFallbackUrl;
        this.files = files == null ? Collections.emptyList() : files;
        this.sha256 = sha256;
    }

    public boolean isBundled() {
        return bundled;
    }
}
