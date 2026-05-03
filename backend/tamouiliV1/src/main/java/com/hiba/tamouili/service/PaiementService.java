package com.hiba.tamouili.service;

import com.hiba.tamouili.dto.PaiementDTO;
import com.hiba.tamouili.entity.Paiement;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PaiementService {
    Paiement confirmerPaiement(Long echeanceId, Long employeId);
    String uploadRecu(Long echeanceId, MultipartFile file);
    Resource downloadRecu(Long echeanceId);
    List<PaiementDTO> getPaiementsByFinancement(Long financementId);
}
