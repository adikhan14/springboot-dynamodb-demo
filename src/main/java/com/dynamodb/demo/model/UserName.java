package com.dynamodb.demo.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
public class UserName {

    private String userName;
    private String userId;

    public UserName() {}

    public UserName(String userName, String userId) {
        this.userName = userName;
        this.userId = userId;
    }

    @DynamoDbPartitionKey
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
}
