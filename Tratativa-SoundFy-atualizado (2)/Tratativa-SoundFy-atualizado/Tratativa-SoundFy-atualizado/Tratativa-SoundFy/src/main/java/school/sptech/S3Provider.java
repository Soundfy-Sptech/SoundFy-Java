package school.sptech;

import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public class S3Provider {

    private final AwsCredentialsProvider credentials;
    private final Region region;

    public S3Provider(String regiao) {
        this.credentials = DefaultCredentialsProvider.create();
        this.region = Region.of(regiao);
    }

    public S3Client getS3Client() {
        return S3Client.builder()
                .region(region)
                .credentialsProvider(credentials)
                .build();
    }
}