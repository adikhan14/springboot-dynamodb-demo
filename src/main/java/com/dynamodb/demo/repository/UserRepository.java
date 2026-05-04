package com.dynamodb.demo.repository;

import com.dynamodb.demo.model.User;
import com.dynamodb.demo.model.UserEmail;
import com.dynamodb.demo.model.UserMobile;
import com.dynamodb.demo.model.UserName;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.TransactDeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.TransactPutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.TransactWriteItemsEnhancedRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class UserRepository {

    private final DynamoDbTable<User> userTable;
    private final DynamoDbTable<UserEmail> userEmailTable;
    private final DynamoDbTable<UserName> userNameTable;
    private final DynamoDbTable<UserMobile> userMobileTable;
    private final DynamoDbEnhancedClient enhancedClient;

    public User saveWithUniqueness(User user) {
        enhancedClient.transactWriteItems(TransactWriteItemsEnhancedRequest.builder()
                .addPutItem(userTable, TransactPutItemEnhancedRequest.builder(User.class)
                        .item(user)
                        .build())
                .addPutItem(userNameTable, TransactPutItemEnhancedRequest.builder(UserName.class)
                        .item(new UserName(user.getUserName(), user.getId()))
                        .conditionExpression(Expression.builder().expression("attribute_not_exists(userName)").build())
                        .build())
                .addPutItem(userEmailTable, TransactPutItemEnhancedRequest.builder(UserEmail.class)
                        .item(new UserEmail(user.getEmail(), user.getId()))
                        .conditionExpression(Expression.builder().expression("attribute_not_exists(email)").build())
                        .build())
                .addPutItem(userMobileTable, TransactPutItemEnhancedRequest.builder(UserMobile.class)
                        .item(new UserMobile(user.getMobile(), user.getId()))
                        .conditionExpression(Expression.builder().expression("attribute_not_exists(mobile)").build())
                        .build())
                .build());
        return user;
    }

    public User updateWithUniqueness(User oldUser, User newUser) {
        TransactWriteItemsEnhancedRequest.Builder builder = TransactWriteItemsEnhancedRequest.builder()
                .addPutItem(userTable, TransactPutItemEnhancedRequest.builder(User.class)
                        .item(newUser)
                        .build());

        if (!oldUser.getUserName().equals(newUser.getUserName())) {
            builder.addDeleteItem(userNameTable, TransactDeleteItemEnhancedRequest.builder()
                    .key(Key.builder().partitionValue(oldUser.getUserName()).build()).build());
            builder.addPutItem(userNameTable, TransactPutItemEnhancedRequest.builder(UserName.class)
                    .item(new UserName(newUser.getUserName(), newUser.getId()))
                    .conditionExpression(Expression.builder().expression("attribute_not_exists(userName)").build())
                    .build());
        }

        if (!oldUser.getEmail().equals(newUser.getEmail())) {
            builder.addDeleteItem(userEmailTable, TransactDeleteItemEnhancedRequest.builder()
                    .key(Key.builder().partitionValue(oldUser.getEmail()).build()).build());
            builder.addPutItem(userEmailTable, TransactPutItemEnhancedRequest.builder(UserEmail.class)
                    .item(new UserEmail(newUser.getEmail(), newUser.getId()))
                    .conditionExpression(Expression.builder().expression("attribute_not_exists(email)").build())
                    .build());
        }

        if (!oldUser.getMobile().equals(newUser.getMobile())) {
            builder.addDeleteItem(userMobileTable, TransactDeleteItemEnhancedRequest.builder()
                    .key(Key.builder().partitionValue(oldUser.getMobile()).build()).build());
            builder.addPutItem(userMobileTable, TransactPutItemEnhancedRequest.builder(UserMobile.class)
                    .item(new UserMobile(newUser.getMobile(), newUser.getId()))
                    .conditionExpression(Expression.builder().expression("attribute_not_exists(mobile)").build())
                    .build());
        }

        enhancedClient.transactWriteItems(builder.build());
        return newUser;
    }

    public void deleteUser(User user) {
        enhancedClient.transactWriteItems(TransactWriteItemsEnhancedRequest.builder()
                .addDeleteItem(userTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getId()).build()).build())
                .addDeleteItem(userNameTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getUserName()).build()).build())
                .addDeleteItem(userEmailTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getEmail()).build()).build())
                .addDeleteItem(userMobileTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getMobile()).build()).build())
                .build());
    }

    public Optional<User> findById(String id) {
        Key key = Key.builder().partitionValue(id).build();
        return Optional.ofNullable(userTable.getItem(key));
    }

    public Optional<String> findUserIdByEmail(String email) {
        Key key = Key.builder().partitionValue(email).build();
        return Optional.ofNullable(userEmailTable.getItem(key)).map(UserEmail::getUserId);
    }

    public Optional<String> findUserIdByUserName(String userName) {
        Key key = Key.builder().partitionValue(userName).build();
        return Optional.ofNullable(userNameTable.getItem(key)).map(UserName::getUserId);
    }

    public Optional<String> findUserIdByMobile(String mobile) {
        Key key = Key.builder().partitionValue(mobile).build();
        return Optional.ofNullable(userMobileTable.getItem(key)).map(UserMobile::getUserId);
    }

    public List<User> findAll() {
        return userTable.scan().items().stream().collect(Collectors.toList());
    }

    public List<User> findByCountry(String country) {
        DynamoDbIndex<User> countryIndex = userTable.index("country-index");
        QueryConditional query = QueryConditional.keyEqualTo(Key.builder().partitionValue(country).build());
        return countryIndex.query(query).stream()
                .flatMap(page -> page.items().stream())
                .collect(Collectors.toList());
    }

    // 4 delete operations per user → max 25 users per transaction (100 ops limit)
    private static final int BATCH_SIZE = 25;

    public void deleteAllInBatch(List<User> users) {
        List<User> userList = new ArrayList<>(users);
        for (int i = 0; i < userList.size(); i += BATCH_SIZE) {
            List<User> batch = userList.subList(i, Math.min(i + BATCH_SIZE, userList.size()));
            TransactWriteItemsEnhancedRequest.Builder builder = TransactWriteItemsEnhancedRequest.builder();
            batch.forEach(user -> {
                builder.addDeleteItem(userTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getId()).build()).build());
                builder.addDeleteItem(userNameTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getUserName()).build()).build());
                builder.addDeleteItem(userEmailTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getEmail()).build()).build());
                builder.addDeleteItem(userMobileTable, TransactDeleteItemEnhancedRequest.builder()
                        .key(Key.builder().partitionValue(user.getMobile()).build()).build());
            });
            enhancedClient.transactWriteItems(builder.build());
        }
    }
}
