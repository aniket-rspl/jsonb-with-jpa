package com.rishabhsoft.jsonbtest.service;

import com.rishabhsoft.jsonbtest.dto.UserRequest;
import com.rishabhsoft.jsonbtest.dto.UserResponse;
import com.rishabhsoft.jsonbtest.entity.User;
import com.rishabhsoft.jsonbtest.exception.ResourceNotFoundException;
import com.rishabhsoft.jsonbtest.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll(Boolean active) {
        List<User> users = active == null
                ? userRepository.findAll()
                : active
                    ? userRepository.findByActiveTrue()
                    : userRepository.findAll().stream().filter(user -> !user.isActive()).toList();
        return users.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return toResponse(getUserOrThrow(id));
    }

    @Transactional(readOnly = true)
    public UserResponse findByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
        return toResponse(user);
    }

    public UserResponse create(UserRequest request) {
        User user = new User();
        applyRequest(user, request);
        return toResponse(userRepository.save(user));
    }

    public UserResponse update(Long id, UserRequest request) {
        User user = getUserOrThrow(id);
        applyRequest(user, request);
        mergeExtraData(user, request.getExtraData());
        return toResponse(userRepository.save(user));
    }

    public void delete(Long id) {
        User user = getUserOrThrow(id);
        userRepository.delete(user);
    }

    User getUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void applyRequest(User user, UserRequest request) {
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setActive(request.isActive());
        if (user.getId() == null) {
            user.setExtraData(new HashMap<>(request.getExtraData()));
        }
    }

    private void mergeExtraData(User user, Map<String, Object> incoming) {
        if (incoming == null || incoming.isEmpty()) {
            return;
        }
        Map<String, Object> merged = new HashMap<>(user.getExtraData());
        merged.putAll(incoming);
        user.setExtraData(merged);
    }

    private UserResponse toResponse(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setFirstName(user.getFirstName());
        response.setLastName(user.getLastName());
        response.setActive(user.isActive());
        response.setCreatedAt(user.getCreatedAt());
        response.setExtraData(user.getExtraData());
        return response;
    }
}
