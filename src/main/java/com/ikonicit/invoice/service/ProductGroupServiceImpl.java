package com.ikonicit.invoice.service;

import com.ikonicit.invoice.dto.ProductGroupRequestDTO;
import com.ikonicit.invoice.dto.ProductGroupResponseDTO;
import com.ikonicit.invoice.config.CurrentUser;
import com.ikonicit.invoice.entity.Account;
import com.ikonicit.invoice.entity.ProductGroup;
import com.ikonicit.invoice.exception.ResourceNotFoundException;
import com.ikonicit.invoice.repository.AccountRepository;
import com.ikonicit.invoice.repository.ProductGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductGroupServiceImpl implements ProductGroupService {

    private final ProductGroupRepository productGroupRepo;
    private final AccountRepository accountRepository;

    // ─── CREATE ──────────────────────────────────────
    @Override
    @Transactional
    public ProductGroupResponseDTO create(ProductGroupRequestDTO req) {

        // Check duplicate name
        if (productGroupRepo.existsByNameAndAccount_Id(req.getName(), CurrentUser.accountId())) {
            throw new RuntimeException(
                    "Product group already exists: " + req.getName());
        }

        ProductGroup group = new ProductGroup();
        group.setAccount(accountRepository.findById(CurrentUser.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found")));
        group.setName(req.getName());

        return toResponse(productGroupRepo.save(group));
    }

    // ─── UPDATE ──────────────────────────────────────
    @Override
    @Transactional
    public ProductGroupResponseDTO update(Long id, ProductGroupRequestDTO req) {

        ProductGroup group = findOwnedGroup(id);

        group.setName(req.getName());

        return toResponse(productGroupRepo.save(group));
    }

    // ─── GET BY ID ───────────────────────────────────
    @Override
    public ProductGroupResponseDTO getById(Long id) {

        ProductGroup group = findOwnedGroup(id);

        return toResponse(group);
    }

    // ─── GET ALL ─────────────────────────────────────
    @Override
    public List<ProductGroupResponseDTO> getAll() {
        return productGroupRepo.findByAccount_IdAndIsActiveTrueOrderByCreatedAtDesc(CurrentUser.accountId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ─── DELETE (Soft Delete) ────────────────────────
    @Override
    @Transactional
    public void delete(Long id) {

        ProductGroup group = findOwnedGroup(id);

        group.setIsActive(false);
        productGroupRepo.save(group);
    }

    private ProductGroup findOwnedGroup(Long id) {
        return productGroupRepo.findByIdAndAccount_IdAndIsActiveTrue(id, CurrentUser.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Product group not found"));
    }

    // ─── Entity → Response DTO ───────────────────────
    private ProductGroupResponseDTO toResponse(ProductGroup group) {
        return ProductGroupResponseDTO.builder()
                .id(group.getId())
                .name(group.getName())
                .isActive(group.getIsActive())
                .createdAt(group.getCreatedAt())
                .updatedAt(group.getUpdatedAt())
                .build();
    }
}