package com.contatodo.adapters.outbound.persistence.mapper;

import com.contatodo.adapters.outbound.persistence.document.SaleDocument;
import com.contatodo.adapters.outbound.persistence.document.SalePaymentMethodDocument;
import com.contatodo.adapters.outbound.persistence.document.SaleProductDocument;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SalePaymentMethod;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.model.Money;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for {@link SalePersistenceMapper} product line handling.
 */
class SalePersistenceMapperTest {

    private final SalePersistenceMapper mapper = new SalePersistenceMapper();

    private SaleProduct product(String productOid, String name, int quantity, double partialPrice) {
        return SaleProduct.builder()
                .productOid(productOid)
                .productName(name)
                .quantity(quantity)
                .unitOfMeasureOid("uom-1")
                .partialPrice(partialPrice)
                .unitRealCost(Money.of(10.0))
                .unitPublicCost(Money.of(15.0))
                .build();
    }

    @Test
    void toDocumentPersistsEveryLine() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0), product("product-2", "Azucar", 1, 20.0)))
                .byUserOid("user-1")
                .totalCost(30.0)
                .originalTotalPrice(45.0)
                .totalSalePrice(60.0)
                .build();

        SaleDocument document = mapper.toDocument(sale);

        assertEquals(2, document.getProducts().size());
        assertEquals("product-1", document.getProducts().get(0).getProductOid());
        assertEquals(2, document.getProducts().get(0).getQuantity());
        assertEquals("user-1", document.getUserOid());
        assertEquals("user-1", document.getByUserOid());
        assertNull(document.getProductOid());
    }

    @Test
    void toDocumentKeepsLegacyFieldsForASingleProductSale() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0)))
                .byUserOid("user-1")
                .build();

        SaleDocument document = mapper.toDocument(sale);

        assertEquals("product-1", document.getProductOid());
        assertEquals("Cafe", document.getProductName());
        assertEquals(2, document.getQuantity());
        assertEquals("uom-1", document.getUnitOfMeasureOid());
    }

    @Test
    void toEntityReadsEveryPersistedLine() {
        SaleDocument document = new SaleDocument();
        document.setId("sale-1");
        document.setSaleNumber(1L);
        document.setProducts(List.of(productDocument("product-1", "Cafe", 2), productDocument("product-2", "Azucar", 3)));
        document.setByUserOid("user-1");

        Sale sale = mapper.toEntity(document);

        assertEquals(
                List.of("product-1", "product-2"),
                sale.getProducts().stream().map(line -> line.getProductOid()).toList()
        );
        assertEquals(2, sale.getProducts().size());
        assertEquals(2, sale.getProducts().get(0).getQuantity());
        assertEquals(3, sale.getProducts().get(1).getQuantity());
        assertEquals("user-1", sale.getUserOid());
        assertEquals("user-1", sale.getByUserOid());
    }

    @Test
    void toEntityReadsTheNewUserOidField() {
        SaleDocument document = new SaleDocument();
        document.setId("sale-1");
        document.setSaleNumber(1L);
        document.setProducts(List.of(productDocument("product-1", "Cafe", 2)));
        document.setUserOid("user-new");

        Sale sale = mapper.toEntity(document);

        assertEquals("user-new", sale.getUserOid());
        assertEquals("user-new", sale.getByUserOid());
    }

    @Test
    void toEntityUpgradesALegacySingleProductDocument() {
        SaleDocument document = new SaleDocument();
        document.setId("legacy-sale");
        document.setSaleNumber(3L);
        document.setProductOid("product-legacy");
        document.setProductName("Legacy Cafe");
        document.setQuantity(2);
        document.setUnitOfMeasureOid("uom-legacy");
        document.setTotalCost(20.0);
        document.setOriginalTotalPrice(30.0);
        document.setTotalSalePrice(40.0);
        document.setByUserOid("user-1");

        Sale sale = mapper.toEntity(document);

        assertEquals(1, sale.getProducts().size());
        assertEquals("product-legacy", sale.getProducts().get(0).getProductOid());
        assertEquals("Legacy Cafe", sale.getProducts().get(0).getProductName());
        assertEquals(2, sale.getProducts().get(0).getQuantity());
        assertEquals(40.0, sale.getProducts().get(0).getPartialPrice());
        assertEquals("user-1", sale.getUserOid());
    }

    @Test
    void toDocumentPersistsPaymentMethods() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0)))
                .byUserOid("user-1")
                .totalCost(20.0)
                .originalTotalPrice(30.0)
                .totalSalePrice(40.0)
                .paymentMethods(List.of(
                        SalePaymentMethod.builder().oid("pm-1").name("Cash").amount(15.0).build(),
                        SalePaymentMethod.builder().oid("pm-2").name("Card").amount(25.0).build()
                ))
                .build();

        SaleDocument document = mapper.toDocument(sale);

        assertEquals(2, document.getPaymentMethods().size());
        assertEquals("pm-1", document.getPaymentMethods().get(0).getOid());
        assertEquals("Cash", document.getPaymentMethods().get(0).getName());
        assertEquals(15.0, document.getPaymentMethods().get(0).getAmount());
        assertEquals("pm-2", document.getPaymentMethods().get(1).getOid());
        assertEquals("Card", document.getPaymentMethods().get(1).getName());
        assertEquals(25.0, document.getPaymentMethods().get(1).getAmount());
    }

    @Test
    void toEntityReadsPaymentMethods() {
        SaleDocument document = new SaleDocument();
        document.setId("sale-1");
        document.setSaleNumber(1L);
        document.setProducts(List.of(productDocument("product-1", "Cafe", 2)));
        document.setByUserOid("user-1");
        SalePaymentMethodDocument method = new SalePaymentMethodDocument();
        method.setOid("pm-1");
        method.setName("Cash");
        method.setAmount(40.0);
        document.setPaymentMethods(List.of(method));

        Sale sale = mapper.toEntity(document);

        assertEquals(1, sale.getPaymentMethods().size());
        assertEquals("pm-1", sale.getPaymentMethods().get(0).getOid());
        assertEquals("Cash", sale.getPaymentMethods().get(0).getName());
        assertEquals(40.0, sale.getPaymentMethods().get(0).getAmount());
    }

    @Test
    void roundTripPreservesPaymentMethods() {
        Sale original = Sale.builder()
                .id("sale-1")
                .saleNumber(7L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0)))
                .byUserOid("user-1")
                .totalCost(20.0)
                .originalTotalPrice(30.0)
                .totalSalePrice(40.0)
                .paymentMethods(List.of(
                        SalePaymentMethod.builder().oid("pm-1").name("Cash").amount(15.0).build(),
                        SalePaymentMethod.builder().oid("pm-2").name("Card").amount(25.0).build()
                ))
                .build();

        Sale mapped = mapper.toEntity(mapper.toDocument(original));

        assertEquals(2, mapped.getPaymentMethods().size());
        assertEquals("pm-1", mapped.getPaymentMethods().get(0).getOid());
        assertEquals("Cash", mapped.getPaymentMethods().get(0).getName());
        assertEquals(15.0, mapped.getPaymentMethods().get(0).getAmount());
        assertEquals("pm-2", mapped.getPaymentMethods().get(1).getOid());
        assertEquals("Card", mapped.getPaymentMethods().get(1).getName());
        assertEquals(25.0, mapped.getPaymentMethods().get(1).getAmount());
    }

    @Test
    void mapsMissingPaymentMethodsAsNull() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0)))
                .byUserOid("user-1")
                .totalCost(20.0)
                .originalTotalPrice(30.0)
                .totalSalePrice(40.0)
                .build();

        SaleDocument document = mapper.toDocument(sale);
        Sale mapped = mapper.toEntity(document);

        assertNull(document.getPaymentMethods());
        assertNull(mapped.getPaymentMethods());
    }

    private SaleProductDocument productDocument(String productOid, String name, int quantity) {
        SaleProductDocument document = new SaleProductDocument();
        document.setProductOid(productOid);
        document.setProductName(name);
        document.setQuantity(quantity);
        document.setUnitOfMeasureOid("uom-1");
        document.setPartialPrice(20.0);
        document.setUnitRealCost(10.0);
        document.setUnitPublicCost(15.0);
        return document;
    }

    @Test
    void branchOidSurvivesDocumentRoundTrip() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-1", "Cafe", 2, 40.0)))
                .byUserOid("user-1")
                .branchOid("branch-1")
                .build();

        SaleDocument document = mapper.toDocument(sale);
        Sale mapped = mapper.toEntity(document);

        assertEquals("branch-1", document.getBranchOid());
        assertEquals("branch-1", mapped.getBranchOid());
    }

    @Test
    void legacyDocumentWithoutBranchMapsToNullBranch() {
        SaleDocument document = new SaleDocument();
        document.setId("sale-legacy");
        document.setSaleNumber(1L);
        document.setUserOid("user-1");
        document.setProducts(List.of(productDocument("product-1", "Cafe", 2)));

        assertNull(mapper.toEntity(document).getBranchOid());
    }
}
