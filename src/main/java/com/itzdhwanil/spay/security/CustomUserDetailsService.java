package com.itzdhwanil.spay.security;

import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Optional;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Autowired
    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Try to find user by spayId, email or phone number
        Optional<User> userOptional = userRepository.findBySpayId(username);
        
        if (userOptional.isEmpty()) {
            userOptional = userRepository.findByEmail(username);
        }
        
        if (userOptional.isEmpty()) {
            userOptional = userRepository.findByPhoneNumber(username);
        }
        
        User user = userOptional.orElseThrow(() -> 
            new UsernameNotFoundException("User not found with identifier: " + username)
        );
        
        // Return a Spring Security UserDetails object
        return new org.springframework.security.core.userdetails.User(
                user.getSpayId(),  // Using spayId as the username
                user.getPassword(),
                new ArrayList<>()  // Empty authorities list for now
        );
    }
}