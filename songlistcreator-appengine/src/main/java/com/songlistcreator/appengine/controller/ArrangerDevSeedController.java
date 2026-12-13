package com.songlistcreator.appengine.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogImporter;
import com.songlistcreator.core.application.arranger.catalog.ArrangerCatalogPayload;
import com.songlistcreator.core.application.arranger.catalog.ArrangerImportPreview;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin/dev")
@Profile("local")
@RequiredArgsConstructor
public class ArrangerDevSeedController {

    private final ArrangerCatalogImporter catalogImporter;
    private final ObjectMapper objectMapper;

    @PostMapping("/seed-arrangers")
    public ResponseEntity<Map<String, Object>> seedArrangers() {
        ClassPathResource resource = new ClassPathResource("dev-seed/arranger-catalog-seed.json");
        try (InputStream is = resource.getInputStream()) {
            JsonNode root = objectMapper.readTree(is);
            List<ArrangerCatalogPayload> payloads = new ArrayList<>();
            if (root.isArray()) {
                for (JsonNode node : root) {
                    payloads.add(objectMapper.treeToValue(node, ArrangerCatalogPayload.class));
                }
            } else {
                payloads.add(objectMapper.treeToValue(root, ArrangerCatalogPayload.class));
            }

            List<ArrangerImportPreview> results = new ArrayList<>();
            for (ArrangerCatalogPayload payload : payloads) {
                results.add(catalogImporter.commit(payload));
            }

            log.info("Seeded {} arranger keyboard catalog(s) from dev-seed/arranger-catalog-seed.json", results.size());
            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "keyboardsProcessed", results.size(),
                    "results", results
            ));
        } catch (Exception e) {
            log.error("Failed to seed arranger catalogs", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "error",
                    "message", e.getMessage()
            ));
        }
    }
}
