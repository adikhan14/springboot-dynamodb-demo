package com.dynamodb.demo.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserRequest {
    private String userName;
    private String email;
    private String mobile;
    private String country;
}
