package com.example.inventoryservice.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.inventoryservice.domain.InventoryIdempotencyRecord;
import com.example.inventoryservice.repo.InventoryIdempotencyRepository;
import com.example.inventoryservice.service.InventoryApplicationService;

@RestController
@RequestMapping("/internal/inventory")
public class InventoryInternalController {

    private final InventoryApplicationService inventoryService;
    private final InventoryIdempotencyRepository idempotencyRepository;

    public InventoryInternalController(InventoryApplicationService inventoryService,
                                       InventoryIdempotencyRepository idempotencyRepository) {
        this.inventoryService = inventoryService;
        this.idempotencyRepository = idempotencyRepository;
    }

    @PostMapping("/reserve")
    public StockResponse reserve(@RequestBody StockRequest request,
                                 @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        if (idempotencyKey != null) {
            InventoryIdempotencyRecord existing = idempotencyRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
            if (existing != null) {
                return new StockResponse(existing.isSuccess(), existing.getMessage());
            }
        }

        boolean success = inventoryService.reserve(0L, request.getProductId(), request.getQuantity(), 0L, java.math.BigDecimal.ZERO);
        if (!success) {
            if (idempotencyKey != null) {
                idempotencyRepository.save(new InventoryIdempotencyRecord(idempotencyKey, false, "Insufficient stock"));
            }
            return new StockResponse(false, "Insufficient stock");
        }
        if (idempotencyKey != null) {
            idempotencyRepository.save(new InventoryIdempotencyRecord(idempotencyKey, true, "Reserved"));
        }
        return new StockResponse(true, "Reserved");
    }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@RequestBody StockRequest request,
                        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        if (idempotencyKey != null && idempotencyRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            return;
        }
        inventoryService.release(0L, request.getProductId(), request.getQuantity());
        if (idempotencyKey != null) {
            idempotencyRepository.save(new InventoryIdempotencyRecord(idempotencyKey, true, "Released"));
        }
    }
}

