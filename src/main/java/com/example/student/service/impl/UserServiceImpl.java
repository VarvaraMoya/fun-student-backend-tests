package com.example.student.service.impl;

import com.example.student.dto.user.UserRequest;
import com.example.student.dto.user.UserResponse;
import com.example.student.dto.user.UserResponseList;
import com.example.student.exception.EmailAlreadyExistsException;
import com.example.student.exception.EntityNotFoundException;
import com.example.student.mapper.UserMapper;
import com.example.student.model.User;
import com.example.student.repository.UserRepository;
import com.example.student.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.MessageFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean register(UserRequest userRequest) {
        User user = userMapper.toEntity(userRequest);
        if (user == null || user.getEmail() == null) {
            log.warn("registration_rejected reason=missing_email");
            return false;
        }
        if (userRepository.existsByEmail(user.getEmail())) {
            log.warn("registration_rejected reason=duplicate_email");
            return false;
        }
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        User savedUser = userRepository.save(user);
        log.info("user_registered userId={}", savedUser.getId());
        return true;
    }

    @Override
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(
                        ()->new EntityNotFoundException(
                                MessageFormat.format("User with email {0} not found!", email)));
    }

    @Transactional(readOnly = true)
    @Override
    public UserResponseList findAll() {
        UserResponseList response = userMapper.toListResponse(userRepository.findAll());
        log.debug("users_listed count={}", response.getTotalCount());
        return response;
    }

    @Transactional
    @Override
    public UserResponse save(UserRequest userRequest) {
        if (userRepository.existsByEmail(userRequest.getEmail())) {
            log.warn("user_create_rejected reason=duplicate_email");
            throw new EmailAlreadyExistsException(
                    MessageFormat.format("Email {0} is already exists", userRequest.getEmail()));
        } else {
            User user = new User();
            user.setEmail(userRequest.getEmail());
            user.setPassword(passwordEncoder.encode(userRequest.getPassword()));
            user.setRoles(userRequest.getRoles());
            User savedUser = userRepository.save(user);
            log.info("user_created userId={}", savedUser.getId());
            return userMapper.toResponse(savedUser);
        }
    }

    @Transactional
    @Override
    public UserResponse updateUser(UserRequest userRequest) {
        User existedUser = findByEmail(userRequest.getEmail());
        existedUser.setEmail(userRequest.getEmail());
        existedUser.setRoles(userRequest.getRoles());
        log.info("user_roles_updated userId={}", existedUser.getId());
        return null;
    }

    @Override
    public void deleteById(Long id) {
        userRepository.deleteById(id);
        log.info("user_delete_completed userId={}", id);
    }
}
