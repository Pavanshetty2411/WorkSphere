package com.example.WorkSphere.services;

import com.example.WorkSphere.model.User;
import com.example.WorkSphere.repositories.DailyRoutineRepository; // Import the repository
import com.example.WorkSphere.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate; // Import LocalDate
import java.time.LocalTime;
import java.util.Optional;

@Service
public class UserSerives {

    @Autowired
    private UserRepository userRepository;

    // --- NEW DEPENDENCIES ---
    @Autowired
    private DailyRoutineRepository dailyRoutineRepository;
    @Autowired
    private DailyRoutineServices dailyRoutineService;
    // --- END NEW DEPENDENCIES ---

    /**
     * Handles post-login logic. Creates a new user if one doesn't exist.
     * Also automatically generates a routine for today if one doesn't exist.
     */
    @Transactional
    public User processOAuthPostLogin(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        
        // Find or create the user
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setEmail(email);
                    newUser.setFullName(oauth2User.getAttribute("name"));
                    newUser.setPreferredRoutineStartTime(LocalTime.of(9, 0));
                    newUser.setProfileComplete(false);
                    return userRepository.save(newUser);
                });

        // --- NEW LOGIC FOR AUTOMATIC ROUTINE GENERATION ---
        // Check if a routine for the current day already exists for this user.
        boolean routineExists = dailyRoutineRepository.findByOwnerAndRoutineDate(user, LocalDate.now()).isPresent();
        
        if (!routineExists) {
            System.out.println("No routine found for today for user " + user.getEmail() + ". Generating one automatically.");
            try {
                // If no routine exists, generate one.
                dailyRoutineService.generateRoutine(user, LocalDate.now());
            } catch (Exception e) {
                // Log the error but don't block the login process
                System.err.println("Error automatically generating routine on login: " + e.getMessage());
                e.printStackTrace();
            }
        }
        // --- END OF NEW LOGIC ---

        return user;
    }

    /**
     * Updates a user's profile information.
     */
    @Transactional
    public User updateUserProfile(User currentUser, User userDetails) {
        if (userDetails.getFullName() != null) {
            currentUser.setFullName(userDetails.getFullName());
        }
        if (userDetails.getPreferredRoutineStartTime() != null) {
            currentUser.setPreferredRoutineStartTime(userDetails.getPreferredRoutineStartTime());
        }
        if (userDetails.getWorkingCompany() != null) {
            currentUser.setWorkingCompany(userDetails.getWorkingCompany());
        }
        if (userDetails.getPosition() != null) {
            currentUser.setPosition(userDetails.getPosition());
        }
        if (userDetails.getDateOfBirth() != null) {
            currentUser.setDateOfBirth(userDetails.getDateOfBirth());
        }
        if (userDetails.getPhoneNumber() != null) {
            currentUser.setPhoneNumber(userDetails.getPhoneNumber());
        }
        
        currentUser.setProfileComplete(true);
        return userRepository.save(currentUser);
    }

    /**
     * Deletes a user and all their associated data.
     */
    @Transactional
    public void deleteUser(User user) {
        userRepository.delete(user);
    }

    /**
     * Finds a user by their email address.
     */
    public Optional<User> findUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }
}