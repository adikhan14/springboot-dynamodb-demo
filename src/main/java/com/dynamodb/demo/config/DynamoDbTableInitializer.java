package com.dynamodb.demo.config;

import com.dynamodb.demo.model.User;
import com.dynamodb.demo.model.UserEmail;
import com.dynamodb.demo.model.UserMobile;
import com.dynamodb.demo.model.UserName;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;

@Slf4j
@Component
@RequiredArgsConstructor
public class DynamoDbTableInitializer {

    private final DynamoDbTable<User> userTable;
    private final DynamoDbTable<UserEmail> userEmailTable;
    private final DynamoDbTable<UserName> userNameTable;
    private final DynamoDbTable<UserMobile> userMobileTable;

    @PostConstruct
    public void verifyTablesExist() {
        verifyTable(userTable);
        verifyTable(userEmailTable);
        verifyTable(userNameTable);
        verifyTable(userMobileTable);
    }

    private void verifyTable(DynamoDbTable<?> table) {
        try {
            table.describeTable();
            log.info("DynamoDB table '{}' is ready", table.tableName());
        } catch (ResourceNotFoundException e) {
            throw new IllegalStateException(
                "DynamoDB table '" + table.tableName() + "' does not exist. Please create it before starting the application.", e);
        }
    }
}
