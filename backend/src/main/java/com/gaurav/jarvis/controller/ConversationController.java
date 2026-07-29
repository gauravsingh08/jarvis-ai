package com.gaurav.jarvis.controller;

import com.gaurav.jarvis.dto.ConversationDetailDto;
import com.gaurav.jarvis.dto.ConversationSummaryDto;
import com.gaurav.jarvis.dto.RenameConversationRequest;
import com.gaurav.jarvis.service.ConversationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public List<ConversationSummaryDto> listConversations(
            @RequestParam(required = false) String search
    ) {
        return conversationService.listConversations(search);
    }

    @GetMapping("/{conversationId}")
    public ConversationDetailDto getConversation(@PathVariable String conversationId) {
        return conversationService.getConversation(conversationId);
    }

    @PutMapping("/{conversationId}/rename")
    public ConversationSummaryDto renameConversation(
            @PathVariable String conversationId,
            @Valid @RequestBody RenameConversationRequest request
    ) {
        return conversationService.renameConversation(conversationId, request.title());
    }

    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Map<String, Object>> deleteConversation(@PathVariable String conversationId) {
        boolean deleted = conversationService.deleteConversation(conversationId);
        return ResponseEntity.ok(Map.of(
                "conversationId", conversationId,
                "deleted", deleted
        ));
    }
}
