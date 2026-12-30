package com.contatodo.application.mapper;

import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SalePaymentMethod;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.entities.UnitOfMeasure;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Unit tests for {@link SaleMapper} product and unit of measure joining.
 */
class SaleMapperTest {

    private final SaleMapper mapper = new SaleMapper();

    private SaleProduct product(String productOid, String productName, String unitOfMeasureOid) {
        return SaleProduct.builder()
                .productOid(productOid)
                .productName(productName)
                .quantity(2)
                .unitOfMeasureOid(unitOfMeasureOid)
                .partialPrice(30.0)
                .build();
    }

    private Sale sale(String... unitOfMeasureOids) {
        List<SaleProduct> products = java.util.stream.IntStream.range(0, unitOfMeasureOids.length)
                .mapToObj(index -> product("product-" + index, "Stored name " + index, unitOfMeasureOids[index]))
                .toList();
        return Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(products)
                .byUserOid("user-1")
                .totalCost(20.0)
                .originalTotalPrice(30.0)
                .totalSalePrice(30.0)
                .build();
    }

    private UnitOfMeasure unit(String id, String name, String abrev) {
        return UnitOfMeasure.builder()
                .id(id)
                .name(name)
                .abrev(abrev)
                .companyOid("company-1")
                .isActive(true)
                .isDeleted(false)
                .build();
    }

    private Product currentProduct(String id, String name) {
        return Product.builder()
                .id(id)
                .name(name)
                .stock(10)
                .code("1")
                .isActive(true)
                .build();
    }

    @Test
    void joinsTheCurrentProductNameAndTheUnitDetailsOfEveryLine() {
        SaleResponse response = mapper.toResponseWithDetails(
                sale("uom-1", "uom-2"),
                Map.of(
                        "uom-1", unit("uom-1", "Kilogramo", "kg"),
                        "uom-2", unit("uom-2", "Unidad", "u")
                ),
                Map.of(
                        "product-0", currentProduct("product-0", "Current Cafe"),
                        "product-1", currentProduct("product-1", "Current Sugar")
                ),
                Map.of()
        );

        assertEquals(
                List.of("product-0", "product-1"),
                response.getProducts().stream().map(line -> line.getProductOid()).toList()
        );
        assertEquals("Current Cafe", response.getProducts().get(0).getProductName());
        assertEquals("kg", response.getProducts().get(0).getUnitOfMeasureAbbrev());
        assertEquals("Current Sugar", response.getProducts().get(1).getProductName());
        assertEquals("u", response.getProducts().get(1).getUnitOfMeasureAbbrev());
        assertEquals("user-1", response.getUserOid());
        assertEquals("user-1", response.getByUserOid());
    }

    @Test
    void keepsTheStoredProductNameWhenTheProductIsMissing() {
        SaleResponse response = mapper.toResponseWithDetails(sale("uom-1"), Map.of(), Map.of(), Map.of());

        assertEquals("Stored name 0", response.getProducts().get(0).getProductName());
    }

    @Test
    void keepsUnitFieldsNullForLegacyLinesWithoutUnit() {
        SaleResponse response = mapper.toResponseWithDetails(sale((String) null), Map.of(), Map.of(), Map.of());

        assertEquals(null, response.getProducts().get(0).getUnitOfMeasureName());
        assertEquals(null, response.getProducts().get(0).getUnitOfMeasureAbbrev());
    }

    @Test
    void joinsTheActivePromotionsOfEachProduct() {
        DealResponse promo = new DealResponse();
        promo.setId("deal-1");
        promo.setProductOid("product-0");
        promo.setQuantity(2.0);
        promo.setPrice(25.0);

        SaleResponse response = mapper.toResponseWithDetails(
                sale("uom-1", "uom-2"),
                Map.of(),
                Map.of(),
                Map.of("product-0", List.of(promo))
        );

        assertEquals(List.of(promo), response.getProducts().get(0).getPromotions());
        assertEquals(List.of(), response.getProducts().get(1).getPromotions());
    }

    @Test
    void mapsEverySaleInTheList() {
        List<SaleResponse> responses = mapper.toResponseListWithDetails(
                List.of(sale("uom-1"), sale("uom-2")),
                Map.of(
                        "uom-1", unit("uom-1", "Kilogramo", "kg"),
                        "uom-2", unit("uom-2", "Unidad", "u")
                ),
                Map.of(),
                Map.of()
        );

        assertEquals("kg", responses.get(0).getProducts().get(0).getUnitOfMeasureAbbrev());
        assertEquals("u", responses.get(1).getProducts().get(0).getUnitOfMeasureAbbrev());
    }

    @Test
    void mapsPaymentMethodsWhenPresent() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-0", "Stored name 0", "uom-1")))
                .byUserOid("user-1")
                .totalCost(20.0)
                .originalTotalPrice(30.0)
                .totalSalePrice(30.0)
                .paymentMethods(List.of(
                        SalePaymentMethod.builder().oid("pm-1").name("Cash").amount(10.0).build(),
                        SalePaymentMethod.builder().oid("pm-2").name("Card").amount(20.0).build()
                ))
                .build();

        SaleResponse response = mapper.toResponseWithDetails(sale, Map.of(), Map.of(), Map.of());

        assertEquals(2, response.getPaymentMethods().size());
        assertEquals("pm-1", response.getPaymentMethods().get(0).getOid());
        assertEquals("Cash", response.getPaymentMethods().get(0).getName());
        assertEquals(10.0, response.getPaymentMethods().get(0).getAmount());
        assertEquals("pm-2", response.getPaymentMethods().get(1).getOid());
        assertEquals("Card", response.getPaymentMethods().get(1).getName());
        assertEquals(20.0, response.getPaymentMethods().get(1).getAmount());
    }

    @Test
    void keepsPaymentMethodsNullWhenSaleHasNoMethods() {
        SaleResponse response = mapper.toResponseWithDetails(sale("uom-1"), Map.of(), Map.of(), Map.of());

        assertNull(response.getPaymentMethods());
    }

    @Test
    void mapsBranchOidToTheResponse() {
        Sale sale = Sale.builder()
                .id("sale-1")
                .saleNumber(1L)
                .products(List.of(product("product-0", "Cafe", "uom-1")))
                .byUserOid("user-1")
                .branchOid("branch-1")
                .build();

        assertEquals("branch-1", mapper.toResponse(sale).getBranchOid());
        assertNull(mapper.toResponse(this.sale("uom-1")).getBranchOid());
    }
}
