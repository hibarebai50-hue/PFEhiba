package com.hiba.tamouili;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.repository.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Update password for testing
 */
@Component
public class TestPasswordUpdate implements CommandLineRunner {

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("=== Updating test client password ===");
        
        // Find client by email
        Client client = clientRepository.findByEmail("hibarebai50@gmail.com")
            .orElseThrow(() -> new RuntimeException("Client not found!"));
        
        System.out.println("Found client: " + client.getNom() + " " + client.getPrenom());
        System.out.println("Current password hash: " + client.getMotDePasse());
        
        // Update password to "12345678" with proper BCrypt encoding
        String newPassword = "12345678";
        String encodedPassword = passwordEncoder.encode(newPassword);
        
        System.out.println("New encoded password: " + encodedPassword);
        
        client.setMotDePasse(encodedPassword);
        clientRepository.save(client);
        
        System.out.println("✓ Password updated successfully!");
        System.out.println("You can now login with:");
        System.out.println("  Email: hibarebai50@gmail.com");
        System.out.println("  Password: 12345678");
    }
}
