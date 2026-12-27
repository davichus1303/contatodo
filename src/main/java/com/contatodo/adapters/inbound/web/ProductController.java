package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreateProductRequest;
import com.contatodo.application.dto.request.UpdateProductRequest;
import com.contatodo.application.dto.response.PageResponse;
import com.contatodo.application.dto.response.ProductResponse;
import com.contatodo.application.services.ProductService;
import com.contatodo.shared.constants.ProductConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for product endpoints.
 */
@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    /**
     * Creates a product controller.
     *
     * @param productService Product service.
     */
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Creates a new product.
     *
     * @param request Create product request.
     * @return Created product response.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(@RequestBody CreateProductRequest request) {
        ProductResponse product = productService.createProduct(request);
        return WebResponses.ok(ProductConstants.PRODUCT_CREATED, product);
    }

    /**
     * Updates an existing product.
     *
     * @param id Product identifier.
     * @param request Update product request.
     * @return Updated product response.
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable String id,
            @RequestBody UpdateProductRequest request
    ) {
        ProductResponse product = productService.updateProduct(id, request);
        return WebResponses.ok(ProductConstants.PRODUCT_UPDATED, product);
    }

    /**
     * Retrieves all products.
     *
     * @return List of products.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getAllProducts(
            @RequestParam(required = false) String companyOid) {
        List<ProductResponse> products = productService.getAllProducts(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, products);
    }

    /**
     * Retrieves a page of products with an optional name filter and sorting.
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @param name Optional name fragment to filter by.
     * @param sortBy Sort field: {@code name}, {@code price} or {@code stock}.
     * @param sortDirection Sort direction: {@code asc} or {@code desc}.
     * @param page Zero-based page index.
     * @param size Page size.
     * @return Page of products with the pagination metadata.
     */
    @GetMapping("/page")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> getProductsPage(
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = ProductConstants.PRODUCT_SORT_NAME) String sortBy,
            @RequestParam(defaultValue = ProductConstants.PRODUCT_SORT_DIRECTION_ASC) String sortDirection,
            @RequestParam(defaultValue = ProductConstants.PRODUCT_PAGE_DEFAULT_INDEX) int page,
            @RequestParam(defaultValue = ProductConstants.PRODUCT_PAGE_DEFAULT_SIZE) int size) {
        PageResponse<ProductResponse> products = productService.getProductsPage(
                companyOid, name, sortBy, sortDirection, page, size);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, products);
    }

    /**
     * Retrieves a product by code.
     *
     * @param code Product code.
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Branch to scope the stock check to, may be null.
     * @param onlyWithStock When {@code true}, products without stock greater than zero are excluded.
     * @return Product response.
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductByCode(
            @PathVariable String code,
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam(required = false, defaultValue = "false") boolean onlyWithStock) {
        ProductResponse product = productService.getProductByCode(
                companyOid, branchOid, code, onlyWithStock);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, product);
    }

    /**
     * Retrieves a product by barcode.
     *
     * @param barcode Manufacturer barcode.
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Branch to scope the stock check to, may be null.
     * @param onlyWithStock When {@code true}, products without stock greater than zero are excluded.
     * @return Product response.
     */
    @GetMapping("/barcode/{barcode}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductByBarcode(
            @PathVariable String barcode,
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam(required = false, defaultValue = "false") boolean onlyWithStock) {
        ProductResponse product = productService.getProductByBarcode(
                companyOid, branchOid, barcode, onlyWithStock);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, product);
    }

    /**
     * Retrieves products by name.
     *
     * @param name Product name.
     * @param companyOid Owning company, used when the session has no company claim.
     * @param branchOid Branch to scope the stock check to, may be null.
     * @param limit Optional maximum number of results.
     * @param onlyWithStock When {@code true}, products without stock greater than zero are excluded.
     * @return List of products.
     */
    @GetMapping("/name/{name}")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getProductsByName(
            @PathVariable String name,
            @RequestParam(required = false) String companyOid,
            @RequestParam(required = false) String branchOid,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false, defaultValue = "false") boolean onlyWithStock) {
        List<ProductResponse> products = productService.getProductsByName(
                companyOid, branchOid, name, limit, onlyWithStock);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, products);
    }

    /**
     * Checks whether the company has products without branch assignments.
     *
     * @param companyOid Owning company, used when the session has no company claim.
     * @return True when at least one product has no branch assignments.
     */
    @GetMapping("/has-product-out-of-branch")
    public ResponseEntity<ApiResponse<Boolean>> hasProductOutOfBranch(
            @RequestParam(required = false) String companyOid) {
        boolean result = productService.hasProductOutOfBranch(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, result);
    }

    /**
     * Retrieves available products (stock > 0).
     *
     * @return List of products.
     */
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getAvailableProducts(
            @RequestParam(required = false) String companyOid) {
        List<ProductResponse> products = productService.getAvailableProducts(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, products);
    }
}
