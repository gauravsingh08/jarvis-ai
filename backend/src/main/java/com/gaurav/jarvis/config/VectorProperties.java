package com.gaurav.jarvis.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jarvis.vector")
public class VectorProperties {

    private boolean enabled = true;
    private int dimensions = 768;
    private int defaultTopK = 10;
    private double defaultMinSimilarity = 0.0;
    private boolean seedSampleData = true;
    private String indexType = "hnsw"; // hnsw | ivfflat

    private final Datasource datasource = new Datasource();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getDimensions() {
        return dimensions;
    }

    public void setDimensions(int dimensions) {
        this.dimensions = dimensions;
    }

    public int getDefaultTopK() {
        return defaultTopK;
    }

    public void setDefaultTopK(int defaultTopK) {
        this.defaultTopK = defaultTopK;
    }

    public double getDefaultMinSimilarity() {
        return defaultMinSimilarity;
    }

    public void setDefaultMinSimilarity(double defaultMinSimilarity) {
        this.defaultMinSimilarity = defaultMinSimilarity;
    }

    public boolean isSeedSampleData() {
        return seedSampleData;
    }

    public void setSeedSampleData(boolean seedSampleData) {
        this.seedSampleData = seedSampleData;
    }

    public String getIndexType() {
        return indexType;
    }

    public void setIndexType(String indexType) {
        this.indexType = indexType;
    }

    public Datasource getDatasource() {
        return datasource;
    }

    public static class Datasource {
        private String url = "jdbc:postgresql://localhost:5432/jarvis_vector";
        private String username = "postgres";
        private String password = "postgres";

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
