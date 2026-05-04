package com.dynamodb.demo.service;

import com.dynamodb.demo.model.User;
import com.dynamodb.demo.model.UserRequest;
import com.dynamodb.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public User createUser(UserRequest request) {
        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setUserName(request.getUserName());
        user.setEmail(request.getEmail());
        user.setMobile(request.getMobile());
        user.setCountry(request.getCountry());
        user.setCreatedAt(Instant.now().toString());

        try {
            return userRepository.saveWithUniqueness(user);
        } catch (TransactionCanceledException e) {
            throw new IllegalArgumentException("userName, email, or mobile is already in use");
        }
    }

    public Optional<User> getUserById(String id) {
        return userRepository.findById(id);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public List<User> getUsersByCountry(String country) {
        return userRepository.findByCountry(country);
    }

    public User updateUser(String id, UserRequest request) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));

        User updated = new User();
        updated.setId(existing.getId());
        updated.setCreatedAt(existing.getCreatedAt());
        updated.setVersion(existing.getVersion());
        updated.setUserName(request.getUserName());
        updated.setEmail(request.getEmail());
        updated.setMobile(request.getMobile());
        updated.setCountry(request.getCountry() != null ? request.getCountry() : existing.getCountry());

        try {
            return userRepository.updateWithUniqueness(existing, updated);
        } catch (TransactionCanceledException e) {
            // first cancellation reason corresponds to the user table put (version check)
            boolean versionConflict = !e.cancellationReasons().isEmpty() &&
                    "ConditionalCheckFailed".equals(e.cancellationReasons().get(0).code());
            if (versionConflict) {
                throw new IllegalStateException("User was modified by another request. Please retry.");
            }
            throw new IllegalArgumentException("userName, email, or mobile is already in use");
        }
    }

    public void deleteUser(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found: " + id));
        userRepository.deleteUser(user);
    }

    public void deleteUserByEmail(String email) {
        String userId = userRepository.findUserIdByEmail(email)
                .orElseThrow(() -> new RuntimeException("No user found with email: " + email));
        deleteUser(userId);
    }

    public void deleteUserByUserName(String userName) {
        String userId = userRepository.findUserIdByUserName(userName)
                .orElseThrow(() -> new RuntimeException("No user found with userName: " + userName));
        deleteUser(userId);
    }

    public void deleteUserByMobile(String mobile) {
        String userId = userRepository.findUserIdByMobile(mobile)
                .orElseThrow(() -> new RuntimeException("No user found with mobile: " + mobile));
        deleteUser(userId);
    }

    public void deleteUsersByCountry(String country) {
        List<User> users = userRepository.findByCountry(country);
        userRepository.deleteAllInBatch(users);
    }
}
