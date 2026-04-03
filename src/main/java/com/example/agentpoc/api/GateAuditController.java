package com.example.agentpoc.api;

import com.example.agentpoc.gatekeeper.GateAuditRecord;
import com.example.agentpoc.gatekeeper.GateAuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent/audit")
public class GateAuditController {

    private final GateAuditService gateAuditService;

    public GateAuditController(GateAuditService gateAuditService) {
        this.gateAuditService = gateAuditService;
    }

    @GetMapping("/{requestId}")
    public ResponseEntity<GateAuditRecord> getByRequestId(@PathVariable String requestId) {
        return gateAuditService.findByRequestId(requestId)
            .map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
