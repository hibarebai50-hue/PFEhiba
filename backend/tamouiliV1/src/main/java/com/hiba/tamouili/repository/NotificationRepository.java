package com.hiba.tamouili.repository;

import com.hiba.tamouili.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    List<Notification> findByClient_idClientOrderByDateEnvoiDesc(Long clientId);
    
    List<Notification> findByClient_idClientAndLuFalse(Long clientId);
    
    List<Notification> findByDemande_idDemande(Long demandeId);
    
    List<Notification> findByClient_idClientAndDemande_idDemandeOrderByDateEnvoiDesc(Long clientId, Long demandeId);
    
    long countByClient_idClientAndLuFalse(Long clientId);
    
    List<Notification> findByLuFalse();
    
    // Employee notifications
    List<Notification> findByEmploye_IdOrderByDateEnvoiDesc(Long employeId);
    
    List<Notification> findByEmploye_IdAndLuFalse(Long employeId);
    
    long countByEmploye_IdAndLuFalse(Long employeId);
}