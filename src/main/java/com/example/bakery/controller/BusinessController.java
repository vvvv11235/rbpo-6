package com.example.bakery.controller;

import com.example.bakery.model.*;
import com.example.bakery.service.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business")
public class BusinessController {

    private final IngredientService ingredientService;
    private final BakingRequestService requestService;
    private final ProductionBatchService batchService;

    public BusinessController(IngredientService ingredientService,
                              BakingRequestService requestService,
                              ProductionBatchService batchService) {
        this.ingredientService = ingredientService;
        this.requestService = requestService;
        this.batchService = batchService;
    }

    // 1. Пополнение склада — только ADMIN (склад — зона менеджера)
    @PostMapping("/ingredients/{id}/restock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ingredient> restock(@PathVariable Long id, @RequestParam Double amount) {
        return ResponseEntity.ok(ingredientService.restock(id, amount));
    }

    // 2. Запуск партии — только ADMIN (производство)
    @PostMapping("/batches/start")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductionBatch> startBatch(@RequestParam Long recipeId, @RequestParam Integer quantity) {
        return ResponseEntity.ok(batchService.startBatch(recipeId, quantity));
    }

    // 3. Создание заявки — USER и ADMIN.
    // USER может создать только от своего имени (контекстная проверка).
    @PostMapping("/requests")
    @PreAuthorize("hasRole('ADMIN') or #request.user.username == authentication.name")
    public ResponseEntity<BakingRequest> createRequest(@RequestBody BakingRequest request) {
        return ResponseEntity.ok(requestService.create(request));
    }

    // 4. Завершение партии — только ADMIN
    @PostMapping("/batches/{id}/finish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductionBatch> finishBatch(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.finishBatch(id));
    }

    // 5. Отмена заявки — ADMIN или владелец заявки.
    // Проверка «владелец» вынесена в сервис: по #id мы находим заявку в БД
    // и сравниваем её автора с текущим пользователем.
    @PostMapping("/requests/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN') or @bakingRequestService.isOwner(#id, authentication.name)")
    public ResponseEntity<BakingRequest> cancelRequest(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.cancel(id));
    }

    // 6. Отмена партии — только ADMIN
    @PostMapping("/batches/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductionBatch> cancelBatch(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.cancelBatch(id));
    }
}