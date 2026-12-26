package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.ProductBranchDocument;
import com.contatodo.adapters.outbound.persistence.document.ProductDocument;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.ProductBranch;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between {@link Product} domain entities and MongoDB product documents.
 */
@Component
public class ProductPersistenceMapper implements PersistenceMapper<ProductDocument, Product> {

    /**
     * Maps a product entity to a product document.
     *
     * @param product Product entity.
     * @return Product document.
     */
    public ProductDocument toDocument(Product product) {
        ProductDocument document = new ProductDocument();
        document.setId(product.getId());
        document.setName(product.getName());
        document.setDescription(product.getDescription());
        document.setUnitOfMeasures(product.getUnitOfMeasures());
        document.setPackSize(product.getPackSize());
        document.setStock(product.getStock());
        document.setCode(product.getCode());
        document.setBarcode(product.getBarcode());
        document.setRealCost(product.getRealCost());
        document.setUnitRealCost(product.getUnitRealCost());
        document.setUnitPublicCost(product.getUnitPublicCost());
        document.setUrlPhoto(product.getUrlPhoto());
        document.setIsActive(product.getIsActive());
        document.setByUserOid(product.getByUserOid());
        document.setUpdatedByUserOid(product.getUpdatedByUserOid());
        document.setCompanyOid(product.getCompanyOid() != null
                ? product.getCompanyOid().value()
                : null);
        document.setBranches(product.getBranches().stream()
                .map(this::toBranchDocument)
                .toList());
        document.setCreatedDate(product.getCreatedDate());
        document.setUpdatedDate(product.getUpdatedDate());
        document.setVersion(product.getVersion());
        return document;
    }

    /**
     * Maps a product document to a product entity.
     *
     * @param document Product document.
     * @return Product entity.
     */
    public Product toEntity(ProductDocument document) {
        return Product.builder()
                .id(document.getId())
                .name(document.getName())
                .description(document.getDescription())
                .unitOfMeasures(document.getUnitOfMeasures())
                .packSize(document.getPackSize())
                .stock(document.getStock())
                .code(document.getCode())
                .barcode(document.getBarcode())
                .realCost(document.getRealCost())
                .unitRealCost(document.getUnitRealCost())
                .unitPublicCost(document.getUnitPublicCost())
                .urlPhoto(document.getUrlPhoto())
                .isActive(document.getIsActive())
                .byUserOid(document.getByUserOid())
                .updatedByUserOid(document.getUpdatedByUserOid())
                .companyOid(document.getCompanyOid() != null
                        ? CompanyOid.of(document.getCompanyOid())
                        : null)
                .branches(toBranches(document.getBranches()))
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .version(document.getVersion())
                .build();
    }

    /**
     * Maps a branch assignment entity to its embedded document.
     *
     * @param branch Branch assignment entity.
     * @return Embedded branch assignment document.
     */
    private ProductBranchDocument toBranchDocument(ProductBranch branch) {
        ProductBranchDocument document = new ProductBranchDocument();
        document.setBranchOid(branch.branchOid());
        document.setBranchName(branch.branchName());
        document.setQuantity(branch.quantity());
        return document;
    }

    /**
     * Maps embedded branch assignment documents to domain value objects.
     *
     * @param documents Embedded branch assignment documents, may be null.
     * @return Branch assignment value objects, empty when there are none.
     */
    private List<ProductBranch> toBranches(List<ProductBranchDocument> documents) {
        if (documents == null) {
            return List.of();
        }
        return documents.stream()
                .map(document -> new ProductBranch(
                        document.getBranchOid(),
                        document.getBranchName(),
                        document.getQuantity()
                ))
                .toList();
    }
}
