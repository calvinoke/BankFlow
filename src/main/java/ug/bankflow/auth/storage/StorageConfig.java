package ug.bankflow.auth.storage;

import java.net.URI;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

@Configuration
@ConditionalOnProperty(
        prefix = "bankflow.storage.r2",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
@EnableConfigurationProperties(R2StorageProperties.class)
public class StorageConfig {

    @Bean(destroyMethod = "close")
    public S3Client r2S3Client(R2StorageProperties properties) {

        StaticCredentialsProvider credentials =
                credentials(properties);

        URI endpoint = validateAndGetEndpoint(properties);

        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(credentials)
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .build()
                )
                .build();
    }

    @Bean(destroyMethod = "close")
    public S3Presigner r2S3Presigner(
            R2StorageProperties properties) {

        StaticCredentialsProvider credentials =
                credentials(properties);

        URI endpoint = validateAndGetEndpoint(properties);

        return S3Presigner.builder()
                .endpointOverride(endpoint)
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(credentials)
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .build()
                )
                .build();
    }

    private StaticCredentialsProvider credentials(
            R2StorageProperties properties) {

        validateCredentials(properties);

        AwsBasicCredentials awsCredentials =
                AwsBasicCredentials.create(
                        properties.getAccessKeyId(),
                        properties.getSecretAccessKey()
                );

        return StaticCredentialsProvider.create(awsCredentials);
    }

    private URI validateAndGetEndpoint(
            R2StorageProperties properties) {

        validateCredentials(properties);

        String endpointValue = properties.getEndpoint();

        try {
            URI endpoint = URI.create(endpointValue);

            if (!"https".equalsIgnoreCase(endpoint.getScheme())
                    || endpoint.getHost() == null
                    || endpoint.getUserInfo() != null
                    || endpoint.getQuery() != null
                    || endpoint.getFragment() != null
                    || (endpoint.getPath() != null
                            && !endpoint.getPath().isBlank()
                            && !"/".equals(endpoint.getPath()))) {

                throw new IllegalStateException(
                        "R2 endpoint must be a valid HTTPS endpoint without a path or credentials"
                );
            }

            return endpoint;

        } catch (IllegalArgumentException exception) {

            throw new IllegalStateException(
                    "Invalid Cloudflare R2 endpoint",
                    exception
            );
        }
    }

    private void validateCredentials(
            R2StorageProperties properties) {

        if (isBlank(properties.getEndpoint())
                || isBlank(properties.getBucket())
                || isBlank(properties.getAccessKeyId())
                || isBlank(properties.getSecretAccessKey())) {

            throw new IllegalStateException(
                    "Cloudflare R2 is enabled but its configuration is incomplete. "
                    + "Check R2_ENDPOINT, R2_BUCKET, R2_ACCESS_KEY_ID "
                    + "and R2_SECRET_ACCESS_KEY."
            );
        }

        if (isBlank(properties.getRegion())) {
            throw new IllegalStateException(
                    "Cloudflare R2 region must not be blank"
            );
        }

        if (properties.getProfilePhotoMaxSizeBytes() <= 0
                || properties.getProfilePhotoMaxSizeBytes() > 5_242_880
                || properties.getPresignedUrlTtl() == null
                || properties.getPresignedUrlTtl().isZero()
                || properties.getPresignedUrlTtl().isNegative()
                || properties.getPresignedUrlTtl().compareTo(
                        java.time.Duration.ofDays(7)) > 0) {

            throw new IllegalStateException(
                    "Invalid R2 profile photo size or presigned URL duration"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}