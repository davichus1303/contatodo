package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.SaleDocument;
import com.contatodo.adapters.outbound.persistence.document.SalePaymentMethodDocument;
import com.contatodo.adapters.outbound.persistence.document.SaleProductDocument;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SalePaymentMethod;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.Money;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between {@link Sale} domain entities and MongoDB sale documents.
 */
@Component
public class SalePersistenceMapper implements PersistenceMapper<SaleDocument, Sale> {

    /**
     * Maps a sale entity to a sale document.
     *
     * @param sale Sale entity.
     * @return Sale document.
     */
    public SaleDocument toDocument(Sale sale) {
        SaleDocument document = new SaleDocument();
        document.setId(sale.getId());
        document.setSaleNumber(sale.getSaleNumber());
        document.setProducts(sale.getProducts().stream()
                .map(this::toProductDocument)
                .toList());
        document.setPaymentMethods(toPaymentMethodDocuments(sale.getPaymentMethods()));
        document.setUserOid(sale.getUserOid());
        document.setByUserOid(sale.getByUserOid());
        document.setCompanyOid(sale.getCompanyOid() != null
                ? sale.getCompanyOid().value()
                : null);
        document.setBranchOid(sale.getBranchOid());
        document.setTotalCost(sale.getTotalCost());
        document.setOriginalTotalPrice(sale.getOriginalTotalPrice());
        document.setTotalSalePrice(sale.getTotalSalePrice());
        document.setSaleDate(sale.getSaleDate());
        document.setNotes(sale.getNotes());
        document.setCreatedDate(sale.getCreatedDate());
        document.setUpdatedDate(sale.getUpdatedDate());
        document.setIsDeleted(sale.getIsDeleted());
        applyLegacyFields(document, sale);
        return document;
    }

    /**
     * Maps a sale document to a sale entity.
     *
     * @param document Sale document.
     * @return Sale entity.
     */
    public Sale toEntity(SaleDocument document) {
        return Sale.builder()
                .id(document.getId())
                .saleNumber(document.getSaleNumber())
                .products(toProducts(document))
                .paymentMethods(toPaymentMethods(document.getPaymentMethods()))
                .userOid(document.getUserOid())
                .byUserOid(document.getByUserOid())
                .companyOid(document.getCompanyOid() != null
                        ? CompanyOid.of(document.getCompanyOid())
                        : null)
                .branchOid(document.getBranchOid())
                .totalCost(document.getTotalCost())
                .originalTotalPrice(document.getOriginalTotalPrice())
                .totalSalePrice(document.getTotalSalePrice())
                .saleDate(document.getSaleDate())
                .notes(document.getNotes())
                .createdDate(document.getCreatedDate())
                .updatedDate(document.getUpdatedDate())
                .isDeleted(document.getIsDeleted())
                .build();
    }

    private SaleProductDocument toProductDocument(SaleProduct product) {
        SaleProductDocument document = new SaleProductDocument();
        document.setProductOid(product.getProductOid());
        document.setProductName(product.getProductName());
        document.setQuantity(product.getQuantity());
        document.setUnitOfMeasureOid(product.getUnitOfMeasureOid());
        document.setPartialPrice(product.getPartialPrice());
        document.setUnitRealCost(toDouble(product.getUnitRealCost()));
        document.setUnitPublicCost(toDouble(product.getUnitPublicCost()));
        return document;
    }

    private List<SaleProduct> toProducts(SaleDocument document) {
        List<SaleProductDocument> productDocuments = document.getProducts();
        if (productDocuments != null && !productDocuments.isEmpty()) {
            return productDocuments.stream()
                    .map(this::toProduct)
                    .toList();
        }
        return toLegacyProducts(document);
    }

    private SaleProduct toProduct(SaleProductDocument document) {
        return SaleProduct.builder()
                .productOid(document.getProductOid())
                .productName(document.getProductName())
                .quantity(document.getQuantity())
                .unitOfMeasureOid(document.getUnitOfMeasureOid())
                .partialPrice(document.getPartialPrice())
                .unitRealCost(toMoney(document.getUnitRealCost()))
                .unitPublicCost(toMoney(document.getUnitPublicCost()))
                .build();
    }

    private List<SalePaymentMethodDocument> toPaymentMethodDocuments(List<SalePaymentMethod> paymentMethods) {
        if (paymentMethods == null || paymentMethods.isEmpty()) {
            return null;
        }
        return paymentMethods.stream()
                .map(this::toPaymentMethodDocument)
                .toList();
    }

    private SalePaymentMethodDocument toPaymentMethodDocument(SalePaymentMethod paymentMethod) {
        SalePaymentMethodDocument document = new SalePaymentMethodDocument();
        document.setOid(paymentMethod.getOid());
        document.setName(paymentMethod.getName());
        document.setAmount(paymentMethod.getAmount());
        return document;
    }

    private List<SalePaymentMethod> toPaymentMethods(List<SalePaymentMethodDocument> paymentMethodDocuments) {
        if (paymentMethodDocuments == null || paymentMethodDocuments.isEmpty()) {
            return null;
        }
        return paymentMethodDocuments.stream()
                .map(this::toPaymentMethod)
                .toList();
    }

    private SalePaymentMethod toPaymentMethod(SalePaymentMethodDocument document) {
        return SalePaymentMethod.builder()
                .oid(document.getOid())
                .name(document.getName())
                .amount(document.getAmount())
                .build();
    }

    private List<SaleProduct> toLegacyProducts(SaleDocument document) {
        String legacyProductOid = document.getProductOid();
        if (isBlank(legacyProductOid)) {
            return List.of();
        }
        Integer quantity = document.getQuantity() != null ? document.getQuantity() : 1;
        SaleProduct legacyProduct = SaleProduct.builder()
                .productOid(legacyProductOid)
                .productName(document.getProductName())
                .quantity(quantity)
                .unitOfMeasureOid(document.getUnitOfMeasureOid())
                .partialPrice(document.getTotalSalePrice())
                .unitRealCost(unitMoney(document.getTotalCost(), quantity))
                .unitPublicCost(unitMoney(document.getOriginalTotalPrice(), quantity))
                .build();
        return List.of(legacyProduct);
    }

    private void applyLegacyFields(SaleDocument document, Sale sale) {
        if (sale.getProducts().size() != 1) {
            return;
        }
        SaleProduct product = sale.getProducts().get(0);
        document.setProductOid(product.getProductOid());
        document.setProductName(product.getProductName());
        document.setQuantity(product.getQuantity());
        document.setUnitOfMeasureOid(product.getUnitOfMeasureOid());
    }

    private Money toMoney(Double value) {
        return value != null ? Money.of(value) : null;
    }

    private Money unitMoney(Double total, Integer quantity) {
        if (total == null || quantity == null || quantity <= 0) {
            return null;
        }
        return Money.of(total / quantity);
    }

    private Double toDouble(Money money) {
        return money != null ? money.toDouble() : null;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
