package com.hiba.tamouili.service;

import com.hiba.tamouili.entity.Client;
import java.util.List;
import java.util.Optional;

/**
 * Service pour la gestion des clients
 * Permet la création, mise à jour et récupération des informations client
 */
public interface ClientService {
    
    /**
     * Créer un nouveau client
     * @param client le client à créer
     * @return le client créé
     */
    Client createClient(Client client);
    
    /**
     * Récupérer un client par son ID
     * @param id l'ID du client
     * @return le client trouvé ou vide si non trouvé
     */
    Optional<Client> getClientById(Long id);
    
    /**
     * Récupérer un client par son email
     * @param email l'email du client
     * @return le client trouvé ou vide si non trouvé
     */
    Optional<Client> getClientByEmail(String email);
    
    /**
     * Mettre à jour les informations d'un client
     * @param id l'ID du client à mettre à jour
     * @param client les nouvelles informations du client
     * @return le client mis à jour
     */
    Client updateClient(Long id, Client client);
    
    /**
     * Supprimer un client
     * @param id l'ID du client à supprimer
     */
    void deleteClient(Long id);
    
    /**
     * Récupérer tous les clients
     * @return la liste de tous les clients
     */
    List<Client> getAllClients();
    
    /**
     * Vérifier si un client existe par email
     * @param email l'email à vérifier
     * @return true si le client existe, false sinon
     */
    boolean existsByEmail(String email);
}