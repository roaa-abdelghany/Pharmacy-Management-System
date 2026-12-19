package com.pharmacy.payment;

import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.enums.PaymentStatus;
import java.math.BigDecimal;

public interface PaymentGateway {
    GatewayResult charge(BigDecimal amount, PaymentMethod method) throws Exception;

    record GatewayResult(PaymentStatus status, String transactionReference) { }
}
