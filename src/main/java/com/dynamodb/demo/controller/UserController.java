package com.dynamodb.demo.controller;

import com.dynamodb.demo.model.User;
import com.dynamodb.demo.model.UserRequest;
import com.dynamodb.demo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<?> createUser(@RequestBody UserRequest request) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable String id) {
        return userService.getUserById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/search/country/{country}")
    public ResponseEntity<List<User>> getUsersByCountry(@PathVariable String country) {
        return ResponseEntity.ok(userService.getUsersByCountry(country));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable String id, @RequestBody UserRequest request) {
        try {
            return ResponseEntity.ok(userService.updateUser(id, request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", e.getMessage()));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable String id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/email/{email}")
    public ResponseEntity<Void> deleteUserByEmail(@PathVariable String email) {
        userService.deleteUserByEmail(email);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/username/{userName}")
    public ResponseEntity<Void> deleteUserByUserName(@PathVariable String userName) {
        userService.deleteUserByUserName(userName);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/mobile/{mobile}")
    public ResponseEntity<Void> deleteUserByMobile(@PathVariable String mobile) {
        userService.deleteUserByMobile(mobile);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/country/{country}")
    public ResponseEntity<Void> deleteUsersByCountry(@PathVariable String country) {
        userService.deleteUsersByCountry(country);
        return ResponseEntity.noContent().build();
    }
}
