package io.github.yizhao19.console.knowledge;

import io.github.yizhao19.console.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService service;

    public KnowledgeController(KnowledgeService service) {
        this.service = service;
    }

    public record DocRequest(@NotBlank String title, @NotBlank String content) {
    }

    public record AskRequest(@NotBlank String question, Integer topK) {
    }

    @GetMapping("/docs")
    public ApiResponse<List<KnowledgeService.Document>> docs() {
        return ApiResponse.ok(service.list());
    }

    @PostMapping("/docs")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<KnowledgeService.Document> add(@Valid @RequestBody DocRequest request) {
        return ApiResponse.ok(service.add(request.title(), request.content()));
    }

    @DeleteMapping("/docs/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Boolean>> delete(@PathVariable long id) {
        return ApiResponse.ok(Map.of("deleted", service.delete(id)));
    }

    @PostMapping("/ask")
    public ApiResponse<KnowledgeService.Answer> ask(@Valid @RequestBody AskRequest request) {
        return ApiResponse.ok(service.ask(request.question(),
                request.topK() == null ? 3 : request.topK()));
    }
}
