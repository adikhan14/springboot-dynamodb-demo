package com.dynamodb.demo.config;

import com.dynamodb.demo.model.User;
import com.dynamodb.demo.model.UserEmail;
import com.dynamodb.demo.model.UserMobile;
import com.dynamodb.demo.model.UserName;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;

import java.net.URI;

@Configuration
public class DynamoDbConfig {

    @Value("${aws.region}")
    private String region;

    @Value("${aws.accessKey}")
    private String accessKey;

    @Value("${aws.secretKey}")
    private String secretKey;

    @Value("${aws.dynamodb.endpoint:}")
    private String endpoint;

    @Bean
    public DynamoDbClient dynamoDbClient() {
        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)));

        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    @Bean
    public DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
    }

    @Bean
    public DynamoDbTable<User> userTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table("user", TableSchema.fromBean(User.class));
    }

    @Bean
    public DynamoDbTable<UserEmail> userEmailTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table("user-email", TableSchema.fromBean(UserEmail.class));
    }

    @Bean
    public DynamoDbTable<UserName> userNameTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table("user-username", TableSchema.fromBean(UserName.class));
    }

    @Bean
    public DynamoDbTable<UserMobile> userMobileTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table("user-mobile", TableSchema.fromBean(UserMobile.class));
    }
}
