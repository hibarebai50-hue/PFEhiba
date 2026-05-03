package com.hiba.tamouili.controller;

import com.hiba.tamouili.dto.FinancementClientDTO;
import com.hiba.tamouili.security.UserPrincipal;
import com.hiba.tamouili.service.FinancementService;
import com.hiba.tamouili.service.PaiementService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/client/financements")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ClientFinancementController {

    private final FinancementService financementService;
    private final PaiementService paiementService;

    /**
     * GET /api/client/financements/my-financement
     */
    @GetMapping("/my-financement")
    public ResponseEntity<FinancementClientDTO> getMyFinancement(
            @AuthenticationPrincipal UserPrincipal principal) {
        FinancementClientDTO dto = financementService.getFinancementByClient(principal.getId());
        return ResponseEntity.ok(dto);
    }

    /**
     * PUT /api/client/financements/{id}/echeanciers/{echeanceId}/declarer
     */
    @PutMapping("/{id}/echeanciers/{echeanceId}/declarer")
    public ResponseEntity<Void> declarerPaiement(
            @PathVariable Long id,
            @PathVariable Long echeanceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        financementService.declarerPaiement(echeanceId, principal.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * POST /api/client/financements/{id}/echeanciers/{echeanceId}/demander-recu
     */
    @PostMapping("/{id}/echeanciers/{echeanceId}/demander-recu")
    public ResponseEntity<Void> demanderRecu(
            @PathVariable Long id,
            @PathVariable Long echeanceId,
            @AuthenticationPrincipal UserPrincipal principal) {
        financementService.demanderRecu(echeanceId, principal.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * GET /api/client/financements/{id}/echeanciers/{echeanceId}/recu
     */
    @GetMapping("/{id}/echeanciers/{echeanceId}/recu")
    public ResponseEntity<Resource> downloadRecu(
            @PathVariable Long id,
            @PathVariable Long echeanceId) {
        Resource resource = paiementService.downloadRecu(echeanceId);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
            .body(resource);
    }
}
