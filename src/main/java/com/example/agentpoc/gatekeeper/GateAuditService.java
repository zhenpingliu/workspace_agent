package com.example.agentpoc.gatekeeper;

import com.example.agentpoc.config.GatekeeperProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GateAuditService {

    private static final Logger log = LoggerFactory.getLogger(GateAuditService.class);

    private final GatekeeperProperties properties;
    private final Map<String, GateAuditRecord> records = new ConcurrentHashMap<>();

    public GateAuditService(GatekeeperProperties properties) {
        this.properties = properties;
    }

    public void record(String requestId, String traceId, GateDecision decision) {
        if (!properties.isAuditEnabled()) {
            return;
        }
        GateAuditRecord record = new GateAuditRecord(requestId, traceId, decision);
        records.put(requestId, record);
        log.info("traceId={} gateDecision={} hitRules={} summary={}", traceId, decision.getStatus(), decision.getHitRules(), decision.getSummary());
    }

    public Optional<GateAuditRecord> findByRequestId(String requestId) {
        return Optional.ofNullable(records.get(requestId));
    }
}
