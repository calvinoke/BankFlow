package ug.bankflow.auth.storage;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bankflow.storage.r2")
public class R2StorageProperties {

    private String endpoint;
    private String region = "auto";
    private String bucket;
    private String accessKeyId;
    private String secretAccessKey;

    private Duration presignedUrlTtl = Duration.ofMinutes(5);

    private long profilePhotoMaxSizeBytes = 5 * 1024 * 1024;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getSecretAccessKey() {
        return secretAccessKey;
    }

    public void setSecretAccessKey(String secretAccessKey) {
        this.secretAccessKey = secretAccessKey;
    }

    public Duration getPresignedUrlTtl() {
        return presignedUrlTtl;
    }

    public void setPresignedUrlTtl(Duration presignedUrlTtl) {
        this.presignedUrlTtl = presignedUrlTtl;
    }

    public long getProfilePhotoMaxSizeBytes() {
        return profilePhotoMaxSizeBytes;
    }

    public void setProfilePhotoMaxSizeBytes(long profilePhotoMaxSizeBytes) {
        this.profilePhotoMaxSizeBytes = profilePhotoMaxSizeBytes;
    }
}