package com.example.SARVAM_AI_HACK.service;

import com.example.SARVAM_AI_HACK.dto.user.UserResponse;
import com.example.SARVAM_AI_HACK.dto.user.UserUpdate;
import com.example.SARVAM_AI_HACK.entity.User;
import com.example.SARVAM_AI_HACK.exception.ResourceNotFoundException;
import com.example.SARVAM_AI_HACK.repository.UserRepository;
import com.example.SARVAM_AI_HACK.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(AuthenticatedUser principal) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateCurrentUser(AuthenticatedUser principal, UserUpdate update) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));
        user.setName(update.name().trim());
        user = userRepository.save(user);
        return UserResponse.from(user);
    }
}
