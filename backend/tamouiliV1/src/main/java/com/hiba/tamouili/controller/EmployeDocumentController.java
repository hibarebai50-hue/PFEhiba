package com.hiba.tamouili.controller;

import com.hiba.tamouili.entity.Document;
import com.hiba.tamouili.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/employe/documents")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class EmployeDocumentController {

    private final DocumentService documentService;

    @GetMapping("/{demandeId}")
    public ResponseEntity<List<Map<String, Object>>> getDocumentsByDemande(@PathVariable Long demandeId) {
        List<Document> documents = documentService.getDocumentsByDemandeId(demandeId);
        List<Map<String, Object>> response = documents.stream().map(doc -> {
            Map<String, Object> map = new HashMap<>();
            map.put("idDocument", doc.getIdDocument());
            map.put("typeDocument", doc.getTypeDocument().getNomDocument());
            map.put("typeDocumentId", doc.getTypeDocument().getIdTypeDoc());
            map.put("statut", doc.getStatut());
            map.put("commentaire", doc.getCommentaire());
            map.put("dateUpload", doc.getDateUpload());
            map.put("fichierUrl", doc.getCheminFichier());
            return map;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{documentId}/validate")
    public ResponseEntity<Map<String, Object>> validateDocument(@PathVariable Long documentId) {
        try {
            Document doc = documentService.validerDocument(documentId, null);
            return ResponseEntity.ok(Map.of("success", true, "message", "Document valide", "statut", doc.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @PutMapping("/{documentId}/reject")
    public ResponseEntity<Map<String, Object>> rejectDocument(
            @PathVariable Long documentId,
            @RequestBody Map<String, String> request) {
        try {
            String commentaire = request.getOrDefault("commentaire", "");
            Document doc = documentService.refuserDocument(documentId, commentaire);
            return ResponseEntity.ok(Map.of("success", true, "message", "Document refuse", "statut", doc.getStatut()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }
}
