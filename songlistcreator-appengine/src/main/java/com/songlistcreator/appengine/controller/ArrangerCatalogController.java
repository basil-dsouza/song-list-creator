package com.songlistcreator.appengine.controller;

import com.songlistcreator.core.application.arranger.keyboard.get.KeyboardProvider;
import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardSummaryDTO;
import com.songlistcreator.core.application.arranger.keyboard.list.KeyboardsProvider;
import com.songlistcreator.core.application.arranger.style.list.KeyboardStylesProvider;
import com.songlistcreator.core.application.arranger.style.update.KeyboardStyleUpdater;
import com.songlistcreator.core.application.arranger.voice.list.VoicesProvider;
import com.songlistcreator.core.application.arranger.voice.update.VoiceUpdater;
import com.songlistcreator.core.domain.arranger.Keyboard;
import com.songlistcreator.core.domain.arranger.KeyboardStyle;
import com.songlistcreator.core.domain.arranger.Voice;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/keyboards")
@RequiredArgsConstructor
public class ArrangerCatalogController {

    private final KeyboardsProvider keyboardsProvider;
    private final KeyboardProvider keyboardProvider;
    private final KeyboardStylesProvider stylesProvider;
    private final VoicesProvider voicesProvider;
    private final KeyboardStyleUpdater styleUpdater;
    private final VoiceUpdater voiceUpdater;

    @GetMapping
    public List<KeyboardSummaryDTO> listKeyboards() {
        return keyboardsProvider.listKeyboardSummaries();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Keyboard> getKeyboard(@PathVariable Long id) {
        return keyboardProvider.getKeyboard(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/styles")
    public ResponseEntity<List<KeyboardStyle>> listStyles(@PathVariable Long id) {
        if (keyboardProvider.getKeyboard(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(stylesProvider.listStyles(id));
    }

    @GetMapping("/{id}/voices")
    public ResponseEntity<List<Voice>> listVoices(@PathVariable Long id) {
        if (keyboardProvider.getKeyboard(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(voicesProvider.listVoices(id));
    }

    @PutMapping("/{id}/styles/{styleId}/favorite")
    public ResponseEntity<KeyboardStyle> updateStyleFavorite(
            @PathVariable Long id,
            @PathVariable Long styleId,
            @RequestBody(required = false) Map<String, Boolean> body) {
        boolean favorite = body != null && Boolean.TRUE.equals(body.get("favorite"));
        return styleUpdater.updateFavorite(id, styleId, favorite)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/voices/{voiceId}/favorite")
    public ResponseEntity<Voice> updateVoiceFavorite(
            @PathVariable Long id,
            @PathVariable Long voiceId,
            @RequestBody(required = false) Map<String, Boolean> body) {
        boolean favorite = body != null && Boolean.TRUE.equals(body.get("favorite"));
        return voiceUpdater.updateFavorite(id, voiceId, favorite)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
