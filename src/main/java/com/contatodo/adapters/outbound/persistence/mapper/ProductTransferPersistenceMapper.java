package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.ProductTransferDocument;
import com.contatodo.adapters.outbound.persistence.document.ProductTransferItemDocument;
import com.contatodo.domain.entities.ProductTransfer;
import com.contatodo.domain.entities.ProductTransferItem;
import com.contatodo.domain.model.CompanyOid;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between {@link ProductTransfer} domain entities and MongoDB transfer documents.
 */
@Component
public class ProductTransferPersistenceMapper implements PersistenceMapper<ProductTransferDocument, ProductTransfer> {

    /**
     * Maps a product transfer entity to a document.
     *
     * @param productTransfer Product transfer entity.
     * @return Product transfer document.
     */
    public ProductTransferDocument toDocument(ProductTransfer productTransfer) {
        ProductTransferDocument document = new ProductTransferDocument();
        document.setId(productTransfer.getId());
        document.setProducts(productTransfer.getProducts().stream()
                .map(this::toItemDocument)
                .toList());
        document.setByUserOid(productTransfer.getByUserOid());
        document.setCompanyOid(productTransfer.getCompanyOid() != null
                ? productTransfer.getCompanyOid().value()
                : null);
        document.setCreatedDate(productTransfer.getCreatedDate());
        document.setUpdatedDate(productTransfer.getUpdatedDate());
        document.setIsDeleted(productTransfer.getIsDeleted());
        return document;
    }

    /**
     * Maps a product transfer document to an entity.
     *
     * @param document Product transfer document.
     * @return Product transfer entity.
     */
    public ProductTransfer toEntity(ProductTransferDocument document) {
        return ProductTransfer.builder()
                .id(document.getId())
                .products(toItems(document.getProducts()))
                .byUserOid(document.getByUserOid())
                .companyOid(document.getCompanyOid() != null
                        ? CompanyOid.of(document.getCompanyOid())
                        : null)
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .isDeleted(document.getIsDeleted())
                .build();
    }

    private ProductTransferItemDocument toItemDocument(ProductTransferItem item) {
        ProductTransferItemDocument document = new ProductTransferItemDocument();
        document.setProductOid(item.getProductOid());
        document.setProductName(item.getProductName());
        document.setQuantity(item.getQuantity());
        document.setUnitOfMeasureOid(item.getUnitOfMeasureOid());
        document.setUnitName(item.getUnitName());
        document.setOriginBranchOid(item.getOriginBranchOid());
        document.setOriginBranchName(item.getOriginBranchName());
        document.setDestinationBranchOid(item.getDestinationBranchOid());
        document.setDestinationBranchName(item.getDestinationBranchName());
        return document;
    }

    private List<ProductTransferItem> toItems(List<ProductTransferItemDocument> documents) {
        if (documents == null) {
            return List.of();
        }
        return documents.stream()
                .map(this::toItem)
                .toList();
    }

    private ProductTransferItem toItem(ProductTransferItemDocument document) {
        return ProductTransferItem.builder()
                .productOid(document.getProductOid())
                .productName(document.getProductName())
                .quantity(document.getQuantity())
                .unitOfMeasureOid(document.getUnitOfMeasureOid())
                .unitName(document.getUnitName())
                .originBranchOid(document.getOriginBranchOid())
                .originBranchName(document.getOriginBranchName())
                .destinationBranchOid(document.getDestinationBranchOid())
                .destinationBranchName(document.getDestinationBranchName())
                .build();
    }
}
