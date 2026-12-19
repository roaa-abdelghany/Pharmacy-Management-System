package com.pharmacy.payment;

import com.pharmacy.enums.PaymentMethod;
import com.pharmacy.enums.PaymentStatus;
import java.math.BigDecimal;
import java.util.UUID;

public final class SimulatedPaymentGateway implements PaymentGateway {
    @Override
    public GatewayResult charge(BigDecimal amount, PaymentMethod method) {
        if (method == PaymentMethod.CASH) {
            throw new IllegalArgumentException("Cash payments do not use the gateway.");
        }
        return new GatewayResult(PaymentStatus.SUCCESSFUL, "SIM-" + UUID.randomUUID());
    }
}
