package com.contatodo.domain.repositories;

import com.contatodo.domain.entities.Product;
import com.contatodo.domain.model.CompanyOid;
import com.contatodo.domain.model.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Port for product persistence operations.
 */
public interface ProductRepository {

    /**
     * Saves a product.
     *
     * @param product Product to save.
     * @return Saved product.
     */
    Product save(Product product);

    /**
     * Saves a batch of products.
     *
     * @param products Products to save.
     * @return Saved products.
     */
    List<Product> saveAll(List<Product> products);

    /**
     * Finds a product by identifier.
     *
     * @param id Product identifier.
     * @return Optional product.
     */
    Optional<Product> findById(String id);

    /**
     * Finds a product by identifier within the given company.
     *
     * <p>Unlike {@link #findById(String)} this never crosses the company
     * boundary, so a session scoped to one company cannot reach the catalog of
     * another one through a write flow such as creating a sale.</p>
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param id Product identifier.
     * @return Optional product owned by that company.
     */
    Optional<Product> findByIdAndCompany(CompanyOid companyOid, String id);

    /**
     * Finds the products matching the given identifiers inside a company.
     *
     * <p>The company filter is always applied, so a sale can only load
     * products that belong to the same company as the sale.</p>
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param ids Product identifiers.
     * @return Products found inside the company.
     */
    List<Product> findByIds(CompanyOid companyOid, Collection<String> ids);

    /**
     * Finds all products for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @return List of products.
     */
    List<Product> findAll(CompanyOid companyOid);

    /**
     * Finds products of the company that have no branch assignments.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @return Products without branch assignments.
     */
    List<Product> findAllWithoutBranches(CompanyOid companyOid);

    /**
     * Finds a page of products for the given company.
     *
     * <p>When {@code name} is not blank, only products whose name contains it
     * (case-insensitive) are matched. {@code sortBy} is one of the whitelisted
     * sort fields resolved by the adapter; {@code ascending} controls the
     * direction.</p>
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param name Optional name fragment to filter by.
     * @param sortBy Sort field, already validated by the caller.
     * @param ascending Whether to sort ascending.
     * @param page Zero-based page index.
     * @param size Page size.
     * @return Page of matching products with the total element count.
     */
    PageResult<Product> findPage(
            CompanyOid companyOid,
            String name,
            String sortBy,
            boolean ascending,
            int page,
            int size
    );

    /**
     * Finds a product by code for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param code Product code.
     * @param branchOid Branch to scope the stock check to, {@code null} or blank disables the filter.
     * @param onlyWithStock When {@code true}, excludes products whose aggregate stock is not greater than zero.
     * @return Optional product.
     */
    Optional<Product> findByCode(CompanyOid companyOid, String code, String branchOid, boolean onlyWithStock);

    /**
     * Finds a product by barcode for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param barcode Manufacturer barcode.
     * @param branchOid Branch to scope the stock check to, {@code null} or blank disables the filter.
     * @param onlyWithStock When {@code true}, excludes products whose aggregate stock is not greater than zero.
     * @return Optional product.
     */
    Optional<Product> findByBarcode(
            CompanyOid companyOid, String barcode, String branchOid, boolean onlyWithStock);

    /**
     * Finds products by name for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param name Product name.
     * @param limit Maximum number of results, {@code null} or a value lower than 1
     *              returns every match.
     * @param branchOid Branch to scope the stock check to, {@code null} or blank disables the filter.
     * @param onlyWithStock When {@code true}, excludes products whose aggregate stock is not greater than zero.
     * @return List of products.
     */
    List<Product> findByName(
            CompanyOid companyOid, String name, Integer limit, String branchOid, boolean onlyWithStock);

    /**
     * Finds the product with the highest code.
     *
     * @return Optional product with highest code.
     */
    Optional<Product> findTopByOrderByCodeDesc();

    /**
     * Finds products with stock greater than the given amount, for the given company.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param stock Minimum stock.
     * @return List of products.
     */
    List<Product> findByStockGreaterThan(CompanyOid companyOid, Integer stock);

    /**
     * Finds an active product by name.
     *
     * @param name Product name.
     * @return Optional product.
     */
    Optional<Product> findByNameAndIsActiveTrue(String name);

    /**
     * Checks whether any product of the company has positive stock in the given branch.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @param branchOid Branch identifier to inspect.
     * @return {@code true} when at least one product holds more than zero units in the branch.
     */
    boolean existsByCompanyAndBranchWithPositiveStock(CompanyOid companyOid, String branchOid);

    /**
     * Checks whether any product of the company has no branch assignments.
     *
     * @param companyOid Owning company, {@code null} keeps products without a company.
     * @return {@code true} when at least one product has no branches assigned.
     */
    boolean existsByCompanyWithoutBranches(CompanyOid companyOid);
}
