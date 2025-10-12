package com.itzdhwanil.spay.controller;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.itzdhwanil.spay.dto.ChangePasswordRequest;
import com.itzdhwanil.spay.dto.CreateUserRequest;
import com.itzdhwanil.spay.dto.PaginatedResponse;
import com.itzdhwanil.spay.dto.UpdateUserNameRequest;
import com.itzdhwanil.spay.dto.UserResponse;
import com.itzdhwanil.spay.dto.UserSearchParams;
import com.itzdhwanil.spay.entity.User;
import com.itzdhwanil.spay.exception.AuthenticationFailedException;
import com.itzdhwanil.spay.exception.UserNotFoundException;
import com.itzdhwanil.spay.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "User Management", description = "API endpoints for managing users")
public class UserController {
    
    private final UserService userService;
    
    @Autowired
    public UserController(UserService userService) {
        this.userService = userService;
    }
    
    @PostMapping
    @Operation(
        summary = "Create a new user", 
        description = "Creates a new user with the provided details"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201", 
            description = "User created successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid input data or duplicate user details"
        )
    })
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request) {
        
        User user = userService.createUser(
                request.getName(),
                request.getSpayId(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getPassword(),
                request.getAccountType(),
                request.getProfilePictureUrl()
        );
        
        UserResponse response = UserResponse.fromEntity(user);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @GetMapping
    @Operation(
        summary = "Get users with pagination and filtering", 
        description = "Returns a paginated list of users, optionally filtered by search parameters"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully retrieved users",
            content = @Content(schema = @Schema(implementation = PaginatedResponse.class))
        )
    })
    public ResponseEntity<PaginatedResponse<List<UserResponse>>> getUsers(
            @RequestParam(defaultValue = "0") 
            @Parameter(description = "Page number (0-based)", example = "0") 
            int page,
            
            @RequestParam(defaultValue = "10") 
            @Parameter(description = "Number of items per page", example = "10") 
            int size
            ) {
        // Otherwise, return paginated list of all users
        Pageable pageable = PageRequest.of(page, size);
        Page<User> userPage = userService.findAllUsersPaginated(pageable);
        
        List<UserResponse> userResponses = userPage.getContent().stream()
                .map(UserResponse::fromEntity)
                .collect(Collectors.toList());
        
        PaginatedResponse<List<UserResponse>> response = new PaginatedResponse<>();
        response.setContent(userResponses);
        response.setPageNumber(userPage.getNumber());
        response.setPageSize(userPage.getSize());
        response.setTotalPages(userPage.getTotalPages());
        response.setTotalElements(userPage.getTotalElements());
        response.setFirst(userPage.isFirst());
        response.setLast(userPage.isLast());
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/find")
    @Operation(
        summary = "Find user by parameters", 
        description = "Returns a user matching the provided search parameters (spayId, email, or phoneNumber)"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully retrieved user",
            content = @Content(schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "User not found"
        )
    })
    public ResponseEntity<UserResponse> getUserByParameters(
            @Parameter(description = "User search parameters") 
            UserSearchParams params) 
            {
                UserResponse response = findUsersBySearchParams(params)
                .orElseThrow(() -> new UserNotFoundException("with provided parameters"));
            return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{userId}")
    @Operation(
        summary = "Get user by ID", 
        description = "Returns a user by their UUID"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Successfully retrieved user",
            content = @Content(schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "User not found"
        )
    })
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable 
            @Parameter(description = "User's UUID", example = "123e4567-e89b-12d3-a456-426614174000") 
            UUID userId) {
        
        User user = userService.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        
        UserResponse response = UserResponse.fromEntity(user);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/{userId}/name")
    @Operation(
        summary = "Update user's name", 
        description = "Updates a user's name by their UUID"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Name updated successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "User not found"
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid input data"
        )
    })
    public ResponseEntity<UserResponse> updateUserName(
            @PathVariable 
            @Parameter(description = "User's UUID", example = "123e4567-e89b-12d3-a456-426614174000") 
            UUID userId,
            
            @Valid @RequestBody UpdateUserNameRequest request) {
        
        User updatedUser = userService.updateUser(
                userId,
                request.getName(),
                null, // email not changing
                null, // phoneNumber not changing
                null  // profilePictureUrl not changing
        );
        
        UserResponse response = UserResponse.fromEntity(updatedUser);
        return ResponseEntity.ok(response);
    }
    
    @DeleteMapping("/{userId}")
    @Operation(
        summary = "Delete a user", 
        description = "Deletes a user by their UUID"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204", 
            description = "User deleted successfully"
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "User not found"
        )
    })
    public ResponseEntity<Void> deleteUser(
            @PathVariable 
            @Parameter(description = "User's UUID", example = "123e4567-e89b-12d3-a456-426614174000") 
            UUID userId) {
        
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }
    
    @PutMapping("/{userId}/password")
    @Operation(
        summary = "Change user's password", 
        description = "Changes a user's password after verifying the current password"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200", 
            description = "Password changed successfully",
            content = @Content(schema = @Schema(implementation = UserResponse.class))
        ),
        @ApiResponse(
            responseCode = "404", 
            description = "User not found"
        ),
        @ApiResponse(
            responseCode = "401", 
            description = "Current password is incorrect"
        ),
        @ApiResponse(
            responseCode = "400", 
            description = "Invalid input data"
        )
    })
    public ResponseEntity<UserResponse> changePassword(
            @PathVariable 
            @Parameter(description = "User's UUID", example = "123e4567-e89b-12d3-a456-426614174000") 
            UUID userId,
            
            @Valid @RequestBody ChangePasswordRequest request) {
        
        try {
            User updatedUser = userService.changePassword(
                    userId,
                    request.getCurrentPassword(),
                    request.getNewPassword()
            );
            
            UserResponse response = UserResponse.fromEntity(updatedUser);
            return ResponseEntity.ok(response);
        } catch (AuthenticationFailedException e) {
            // This will be handled by the global exception handler
            throw e;
        }
    }
    
    /**
     * Helper method to find users based on search parameters
     */
    private Optional<UserResponse> findUsersBySearchParams(UserSearchParams params) {
        if (params.getSpayId() != null) {
            return userService.findBySpayId(params.getSpayId())
                    .map(UserResponse::fromEntity);
        }
        
        if (params.getEmail() != null) {
            return userService.findByEmail(params.getEmail())
                    .map(UserResponse::fromEntity); 
        }
        
        if (params.getPhoneNumber() != null) {
            return userService.findByPhoneNumber(params.getPhoneNumber())
                    .map(UserResponse::fromEntity);
        }

        return Optional.empty();
    }
}