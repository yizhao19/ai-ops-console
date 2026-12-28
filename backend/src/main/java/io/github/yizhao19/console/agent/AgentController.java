package io.github.yizhao19.console.agent;

import io.github.yizhao19.console.common.ApiResponse;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService service;

    public AgentController(AgentService service) {
        this.service = service;
    }

    @Scheduled(fixedRate = 2000)
    void refill() {
        service.refill();
    }

    @GetMapping("/tools")
    public ApiResponse<List<AgentService.ToolDef>> tools() {
        return ApiResponse.ok(service.tools());
    }

    @PostMapping("/tools/{name}/call")
    public ApiResponse<AgentService.AuditEntry> call(@PathVariable String name, Authentication auth) {
        List<String> permissions = auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", ""))
                .flatMap(role -> role.equals("ADMIN")
                        ? List.of("order:read", "order:write", "notify:send").stream()
                        : List.of("order:read").stream())
                .toList();
        return ApiResponse.ok(service.call(auth.getName(), permissions, name));
    }

    @GetMapping("/audit")
    public ApiResponse<List<AgentService.AuditEntry>> audit() {
        return ApiResponse.ok(service.auditLog());
    }
}
