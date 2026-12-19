package com.pharmacy.service;

import com.pharmacy.model.SaleItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SalesServiceTest {
    private final SalesService service = new SalesService();

    @Test
    void calculatesItemSubtotalExactly() {
        assertEquals(new BigDecimal("75.00"),
                service.calculateSubtotal(3, new BigDecimal("25.00")));
    }

    @Test
    void calculatesCartTotalFromLineSubtotals() {
        SaleItem first = new SaleItem(0, 0, 1, 2,
                new BigDecimal("12.50"), new BigDecimal("25.00"));
        SaleItem second = new SaleItem(0, 0, 2, 1,
                new BigDecimal("40.00"), new BigDecimal("40.00"));
        assertEquals(new BigDecimal("65.00"), service.calculateTotal(List.of(first, second)));
    }

    @Test
    void rejectsZeroOrNegativeQuantity() {
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateSubtotal(0, new BigDecimal("10.00")));
        assertThrows(IllegalArgumentException.class,
                () -> service.calculateSubtotal(-1, new BigDecimal("10.00")));
    }
}
