package com.contatodo.application.mapper;

import com.contatodo.application.dto.response.DealResponse;
import com.contatodo.application.dto.response.SalePaymentMethodResponse;
import com.contatodo.application.dto.response.SaleProductResponse;
import com.contatodo.application.dto.response.SaleResponse;
import com.contatodo.domain.entities.Product;
import com.contatodo.domain.entities.Sale;
import com.contatodo.domain.entities.SalePaymentMethod;
import com.contatodo.domain.entities.SaleProduct;
import com.contatodo.domain.entities.UnitOfMeasure;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mapper for sale responses.
 *
 * <p>Sale creation is handled by the domain factory {@link Sale#place(...)};
 * this mapper only translates entities to response DTOs.</p>
 */
@Component
public class SaleMapper implements ResponseMapper<Sale, SaleResponse> {

    /**
     * Maps a sale entity to a response DTO.
     *
     * @param sale Sale entity.
     * @return Sale response.
     */
    public SaleResponse toResponse(Sale sale) {
        return toResponseWithDetails(sale, Map.of(), Map.of(), Map.of());
    }

    /**
     * Maps sales to responses joining the current product names and the unit
     * of measure details of every product line.
     *
     * <p>Only products and units present in the supplied maps are joined. A
     * product missing from the catalog keeps the name snapshot stored in the
     * sale, while a legacy line without a unit keeps a {@code null} unit name
     * and abbreviation.</p>
     *
     * @param sales Sale entities.
     * @param unitsByOid Units of measure keyed by identifier.
     * @param productsByOid Products keyed by identifier.
     * @param promotionsByProductOid Active promotions keyed by product identifier.
     * @return Sale responses with joined product and unit details.
     */
    public List<SaleResponse> toResponseListWithDetails(
            List<Sale> sales,
            Map<String, UnitOfMeasure> unitsByOid,
            Map<String, Product> productsByOid,
            Map<String, List<DealResponse>> promotionsByProductOid
    ) {
        return sales.stream()
                .map(sale -> toResponseWithDetails(sale, unitsByOid, productsByOid, promotionsByProductOid))
                .toList();
    }

    /**
     * Maps a sale to a response joining product names and unit details.
     *
     * @param sale Sale entity.
     * @param unitsByOid Units of measure keyed by identifier.
     * @param productsByOid Products keyed by identifier.
     * @param promotionsByProductOid Active promotions keyed by product identifier.
     * @return Sale response with joined product and unit details.
     */
    public SaleResponse toResponseWithDetails(
            Sale sale,
            Map<String, UnitOfMeasure> unitsByOid,
            Map<String, Product> productsByOid,
            Map<String, List<DealResponse>> promotionsByProductOid
    ) {
        SaleResponse response = new SaleResponse();
        response.setId(sale.getId());
        response.setSaleNumber(sale.getSaleNumber());
        response.setProducts(sale.getProducts().stream()
                .map(product -> toProductResponse(product, unitsByOid, productsByOid, promotionsByProductOid))
                .toList());
        if (sale.getPaymentMethods() != null) {
            response.setPaymentMethods(sale.getPaymentMethods().stream()
                    .map(this::toPaymentMethodResponse)
                    .toList());
        }
        response.setUserOid(sale.getUserOid());
        response.setByUserOid(sale.getByUserOid());
        response.setBranchOid(sale.getBranchOid());
        response.setTotalCost(sale.getTotalCost());
        response.setOriginalTotalPrice(sale.getOriginalTotalPrice());
        response.setTotalSalePrice(sale.getTotalSalePrice());
        response.setSaleDate(sale.getSaleDate());
        response.setNotes(sale.getNotes());
        response.setCreatedDate(sale.getCreatedDate());
        response.setUpdatedDate(sale.getUpdatedDate());
        return response;
    }

    private SaleProductResponse toProductResponse(
            SaleProduct product,
            Map<String, UnitOfMeasure> unitsByOid,
            Map<String, Product> productsByOid,
            Map<String, List<DealResponse>> promotionsByProductOid
    ) {
        SaleProductResponse response = new SaleProductResponse();
        response.setProductOid(product.getProductOid());
        response.setProductName(resolveProductName(product, productsByOid));
        response.setQuantity(product.getQuantity());
        response.setUnitOfMeasureOid(product.getUnitOfMeasureOid());
        response.setPartialPrice(product.getPartialPrice());
        Optional<UnitOfMeasure> unit = Optional.ofNullable(product.getUnitOfMeasureOid())
                .map(unitsByOid::get);
        response.setUnitOfMeasureName(unit.map(UnitOfMeasure::getName).orElse(null));
        response.setUnitOfMeasureAbbrev(unit.map(UnitOfMeasure::getAbrev).orElse(null));
        response.setPromotions(promotionsByProductOid.getOrDefault(
                product.getProductOid(), List.of()));
        return response;
    }

    private String resolveProductName(SaleProduct product, Map<String, Product> productsByOid) {
        return Optional.ofNullable(product.getProductOid())
                .map(productsByOid::get)
                .map(Product::getName)
                .orElse(product.getProductName());
    }

    private SalePaymentMethodResponse toPaymentMethodResponse(SalePaymentMethod paymentMethod) {
        SalePaymentMethodResponse response = new SalePaymentMethodResponse();
        response.setOid(paymentMethod.getOid());
        response.setName(paymentMethod.getName());
        response.setAmount(paymentMethod.getAmount());
        return response;
    }
}
