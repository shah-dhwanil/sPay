package com.itzdhwanil.spay.security;

import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.repository.UserRepository;

/**
 * Utility class to get information about the currently authenticated user
 */
@Component
public class CurrentUser {
    
    private final UserRepository userRepository;
    
    @Autowired
    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }
    
    /**
     * Get the current authenticated user's spayId
     * 
     * @return the authenticated user's spayId
     */
    public String getSpayId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        
        return authentication.getName();
    }
    
    /**
     * Get the current authenticated user's entity
     * 
     * @return the authenticated user entity
     * @throws UserNotFoundException if the user isn't found
     */
    public User getUser() {
        String spayId = getSpayId();
        if (spayId == null) {
            throw new UserNotFoundException("No authenticated user found");
        }
        
        return userRepository.findBySpayId(spayId)
                .orElseThrow(() -> new UserNotFoundException("User with spayId " + spayId + " not found"));
    }
    
    /**
     * Check if the provided user ID matches the authenticated user's ID
     * 
     * @param userId the user ID to check
     * @return true if the ID matches the authenticated user, false otherwise
     */
    public boolean isCurrentUser(UUID userId) {
        if (userId == null) {
            return false;
        }
        
        User currentUser = getUser();
        return userId.equals(currentUser.getId());
    }
}