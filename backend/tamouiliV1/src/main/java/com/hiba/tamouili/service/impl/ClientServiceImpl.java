package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.entity.Client;
import com.hiba.tamouili.repository.ClientRepository;
import com.hiba.tamouili.service.ClientService;
import com.hiba.tamouili.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Implémentation du service Client
 * Gère la création, mise à jour et récupération des informations client
 */
@Service
public class ClientServiceImpl implements ClientService {

    @Autowired
    private ClientRepository clientRepository;
    
    @Autowired
    private NotificationService notificationService;

    @Override
    public Client createClient(Client client) {
        // Vérifier si un client avec cet email existe déjà
        if (client.getEmail() != null && clientRepository.existsByEmail(client.getEmail())) {
            throw new IllegalArgumentException("Un client avec cet email existe déjà: " + client.getEmail());
        }
        
        Client savedClient = clientRepository.save(client);
        
        // Create welcome notification
        try {
            String welcomeMessage = String.format(
                "Bienvenue Mr/Mme %s %s sur Tamouili, votre partenaire de financement à Banque Zitouna",
                savedClient.getPrenom(),
                savedClient.getNom()
            );
            
            notificationService.envoyerNotification(
                savedClient.getIdClient(), 
                null, 
                welcomeMessage,
                "Bienvenue sur Tamouili"
            );
        } catch (Exception e) {
            // Log error but don't fail client creation
            System.err.println("Failed to create welcome notification: " + e.getMessage());
        }
        
        return savedClient;
    }

    @Override
    public Optional<Client> getClientById(Long id) {
        return clientRepository.findById(id);
    }

    @Override
    public Optional<Client> getClientByEmail(String email) {
        return clientRepository.findByEmail(email);
    }

    @Override
    public Client updateClient(Long id, Client clientDetails) {
        Client existingClient = clientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Client non trouvé avec l'ID: " + id));

        // Mettre à jour les champs du client existant
        existingClient.setNom(clientDetails.getNom());
        existingClient.setPrenom(clientDetails.getPrenom());
        existingClient.setEmail(clientDetails.getEmail());
        existingClient.setTelephone(clientDetails.getTelephone());
        existingClient.setDateNaissance(clientDetails.getDateNaissance());
        existingClient.setAdresse(clientDetails.getAdresse());
        existingClient.setStatutClient(clientDetails.getStatutClient());

        return clientRepository.save(existingClient);
    }

    @Override
    public void deleteClient(Long id) {
        if (!clientRepository.existsById(id)) {
            throw new IllegalArgumentException("Client non trouvé avec l'ID: " + id);
        }
        clientRepository.deleteById(id);
    }

    @Override
    public List<Client> getAllClients() {
        return clientRepository.findAll();
    }

    @Override
    public boolean existsByEmail(String email) {
        return clientRepository.existsByEmail(email);
    }
}