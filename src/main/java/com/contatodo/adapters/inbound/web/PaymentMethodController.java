package com.contatodo.adapters.inbound.web;

import com.contatodo.application.dto.request.CreatePaymentMethodRequest;
import com.contatodo.application.dto.request.UpdatePaymentMethodRequest;
import com.contatodo.application.dto.response.PaymentMethodResponse;
import com.contatodo.application.services.PaymentMethodService;
import com.contatodo.shared.constants.PaymentMethodConstants;
import com.contatodo.shared.constants.ResponseConstants;
import com.contatodo.shared.response.ApiResponse;
import com.contatodo.shared.response.WebResponses;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for payment method endpoints.
 */
@RestController
public class PaymentMethodController {

    private final PaymentMethodService paymentMethodService;

    /**
     * Creates a payment method controller.
     *
     * @param paymentMethodService Payment method service.
     */
    public PaymentMethodController(PaymentMethodService paymentMethodService) {
        this.paymentMethodService = paymentMethodService;
    }

    /**
     * Retrieves every non-deleted payment method of the resolved company, regardless of
     * its active flag.
     *
     * @param companyOid Company identifier supplied in the request.
     * @return List of payment methods.
     */
    @GetMapping("/payment-methods")
    public ResponseEntity<ApiResponse<List<PaymentMethodResponse>>> getPaymentMethods(
            @RequestParam(required = false) String companyOid) {
        List<PaymentMethodResponse> paymentMethods = paymentMethodService.getPaymentMethods(companyOid);
        return WebResponses.ok(ResponseConstants.SUCCESS_MESSAGE, paymentMethods);
    }

    /**
     * Creates a new payment method for the resolved company.
     *
     * @param request Create payment method request.
     * @return Created payment method.
     */
    @PostMapping("/payment-method")
    public ResponseEntity<ApiResponse<PaymentMethodResponse>> createPaymentMethod(@RequestBody CreatePaymentMethodRequest request) {
        PaymentMethodResponse paymentMethod = paymentMethodService.createPaymentMethod(request);
        return WebResponses.ok(PaymentMethodConstants.CREATED_SUCCESS, paymentMethod);
    }

    /**
     * Updates an existing payment method.
     *
     * @param paymentMethodOid Payment method identifier.
     * @param companyOid Company identifier supplied in the request.
     * @param request Update payment method request.
     * @return Updated payment method.
     */
    @PutMapping("/payment-method/{paymentMethodOid}")
    public ResponseEntity<ApiResponse<PaymentMethodResponse>> updatePaymentMethod(
            @PathVariable String paymentMethodOid,
            @RequestParam(required = false) String companyOid,
            @RequestBody UpdatePaymentMethodRequest request) {
        PaymentMethodResponse paymentMethod = paymentMethodService.updatePaymentMethod(paymentMethodOid, companyOid, request);
        return WebResponses.ok(PaymentMethodConstants.UPDATED_SUCCESS, paymentMethod);
    }

    /**
     * Logically deletes a payment method.
     *
     * @param paymentMethodOid Payment method identifier.
     * @param companyOid Company identifier supplied in the request.
     * @return Success response without the deleted payment method data.
     */
    @DeleteMapping("/payment-method/{paymentMethodOid}")
    public ResponseEntity<ApiResponse<List<Object>>> deletePaymentMethod(
            @PathVariable String paymentMethodOid,
            @RequestParam(required = false) String companyOid) {
        paymentMethodService.deletePaymentMethod(paymentMethodOid, companyOid);
        return WebResponses.okNoData(PaymentMethodConstants.DELETED_SUCCESS);
    }
}
