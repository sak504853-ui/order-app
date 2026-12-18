package com.example.order;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    // STUDENT_ID

    @Mock
    PaymentGateway gateway;

    @InjectMocks
    OrderService service;

    @Test
    void successfulCheckoutIsPaidWithCorrectTotal() {
        when(gateway.charge("C-1", 60.0)).thenReturn(true);

        Order order = service.checkout("C-1", 2, 30.0);

        assertEquals("PAID", order.getStatus());
        assertEquals(60.0, order.getTotal(), 0.001);
        verify(gateway).charge("C-1", 60.0);
    }

    @Test
    void declinedPaymentIsFailed() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(false);

        Order order = service.checkout("C-1", 1, 20.0);

        assertEquals("FAILED", order.getStatus());
        verify(gateway, times(1)).charge("C-1", 20.0);
    }

    @Test
    void missingCustomerIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout(null, 1, 10.0));
        assertThrows(IllegalArgumentException.class, () -> service.checkout("  ", 1, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void quantityZeroIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 0, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void negativeQuantityIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", -3, 10.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void unitPriceZeroIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 1, 0.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void negativeUnitPriceIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.checkout("C-1", 1, -5.0));
        verifyNoInteractions(gateway);
    }

    @Test
    void subtotalExactly100GetsNoDiscount() {
        when(gateway.charge("C-1", 100.0)).thenReturn(true);

        Order order = service.checkout("C-1", 4, 25.0);

        assertEquals(100.0, order.getTotal(), 0.001);
        verify(gateway).charge("C-1", 100.0);
    }

    @Test
    void subtotalAbove100GetsTenPercentDiscount() {
        when(gateway.charge(eq("C-1"), doubleThat(a -> Math.abs(a - 90.9) < 0.001))).thenReturn(true);

        Order order = service.checkout("C-1", 1, 101.0);

        assertEquals(90.9, order.getTotal(), 0.001);
        verify(gateway).charge(eq("C-1"), doubleThat(a -> Math.abs(a - 90.9) < 0.001));
    }

    @Test
    void createdOrderCanBeFoundById() {
        when(gateway.charge(anyString(), anyDouble())).thenReturn(true);

        Order order = service.checkout("C-1", 1, 10.0);

        assertTrue(service.findById(order.getId()).isPresent());
        assertTrue(service.findById("nope").isEmpty());
    }
}
