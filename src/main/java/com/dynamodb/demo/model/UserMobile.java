package com.dynamodb.demo.model;

import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

@DynamoDbBean
public class UserMobile {

    private String mobile;
    private String userId;

    public UserMobile() {}

    public UserMobile(String mobile, String userId) {
        this.mobile = mobile;
        this.userId = userId;
    }

    @DynamoDbPartitionKey
    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
}
