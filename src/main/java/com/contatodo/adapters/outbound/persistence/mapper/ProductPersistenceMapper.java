package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.ProductDocument;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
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
        document.setCreatedDate(product.getCreatedDate());
        document.setUpdatedDate(product.getUpdatedDate());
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
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .build();
    }
}
