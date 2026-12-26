package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.application.services.PaymentMethodService;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for the active payment methods consumed by sales.
 *
 * <p>Unlike the catalog read, this endpoint requires only an authenticated
 * token and returns methods restricted to {@code isActive = true} and
 * {@code isDelete = false} by the repository query.</p>
 */
@RestController
public class SalePaymentMethodController {

    private final PaymentMethodService paymentMethodService;

    /**
     * Creates a sale payment method controller.
     *
     * @param paymentMethodService Payment method service.
     */
    public SalePaymentMethodController(PaymentMethodService paymentMethodService) {
        this.paymentMethodService = paymentMethodService;
    }

    /**
     * Retrieves the active, non-deleted payment methods of the resolved company.
     *
     * @param companyOid Company identifier supplied in the request.
     * @return List of active payment methods.
     */
    @GetMapping("/payment-methods/active")
    public ResponseEntity<ApiResponse<List<PaymentMethodResponse>>> getActivePaymentMethods(
            @RequestParam(required = false) String companyOid) {
        List<PaymentMethodResponse> paymentMethods = paymentMethodService.getActivePaymentMethods(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, paymentMethods);
    }
}
