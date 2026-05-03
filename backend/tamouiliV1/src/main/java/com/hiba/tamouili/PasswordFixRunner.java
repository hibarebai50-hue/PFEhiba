package com.hiba.tamouili;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.repository.ClientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Utility to fix password encoding for existing clients
 */
@Component
public class PasswordFixRunner implements CommandLineRunner {

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("=== Checking client passwords ===");
        
        // Find all clients and check if passwords are BCrypt encoded
        Iterable<Client> clients = clientRepository.findAll();
        int fixedCount = 0;
        
        for (Client client : clients) {
            String currentPassword = client.getMotDePasse();
            
            // Check if password is NOT BCrypt encoded (doesn't start with $2a$)
            if (!currentPassword.startsWith("$2a$")) {
                System.out.println("Fixing password for client: " + client.getEmail());
                
                // Encode the plain text password
                String encodedPassword = passwordEncoder.encode(currentPassword);
                client.setMotDePasse(encodedPassword);
                
                // Save back to database
                clientRepository.save(client);
                fixedCount++;
                
                System.out.println("✓ Fixed password for: " + client.getEmail());
            } else {
                System.out.println("✓ Password already encoded for: " + client.getEmail());
            }
        }
        
        System.out.println("=== Password fix complete ===");
        System.out.println("Fixed " + fixedCount + " client(s)");
    }
}