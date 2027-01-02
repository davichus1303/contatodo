package com.contatodo.application.mapper;

import com.contatodo.application.dto.response.ProductTransferItemResponse;
import com.contatodo.application.dto.response.ProductTransferResponse;
import com.contatodo.domain.entities.ProductTransfer;
import com.contatodo.domain.entities.ProductTransferItem;
import org.springframework.stereotype.Component;

/**
 * Mapper for product transfer entities and response DTOs.
 */
@Component
public class ProductTransferMapper {

    /**
     * Maps a product transfer entity to a response DTO.
     *
     * @param productTransfer Product transfer entity.
     * @return Product transfer response.
     */
    public ProductTransferResponse toResponse(ProductTransfer productTransfer) {
        ProductTransferResponse response = new ProductTransferResponse();
        response.setId(productTransfer.getId());
        response.setProducts(productTransfer.getProducts().stream()
                .map(this::toItemResponse)
                .toList());
        response.setByUserOid(productTransfer.getByUserOid());
        response.setCompanyOid(productTransfer.getCompanyOid() != null
                ? productTransfer.getCompanyOid().value()
                : null);
        response.setCreatedDate(productTransfer.getCreatedDate());
        response.setUpdatedDate(productTransfer.getUpdatedDate());
        response.setIsDeleted(productTransfer.getIsDeleted());
        return response;
    }

    private ProductTransferItemResponse toItemResponse(ProductTransferItem item) {
        ProductTransferItemResponse response = new ProductTransferItemResponse();
        response.setProductOid(item.getProductOid());
        response.setProductName(item.getProductName());
        response.setQuantity(item.getQuantity());
        response.setUnitOfMeasureOid(item.getUnitOfMeasureOid());
        response.setUnitName(item.getUnitName());
        response.setOriginBranchOid(item.getOriginBranchOid());
        response.setOriginBranchName(item.getOriginBranchName());
        response.setDestinationBranchOid(item.getDestinationBranchOid());
        response.setDestinationBranchName(item.getDestinationBranchName());
        return response;
    }
}
