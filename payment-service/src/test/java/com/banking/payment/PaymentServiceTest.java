package com.banking.payment;

import com.banking.payment.dto.PaymentRequest;
import com.banking.payment.entity.Payment;
import com.banking.payment.repository.PaymentRepository;
import com.banking.payment.service.GatewayClientFactory;
import com.banking.payment.service.PaymentService;
import com.banking.payment.service.StripeGatewayClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock PaymentRepository paymentRepository;
    @Mock GatewayClientFactory gatewayClientFactory;
    @Mock StripeGatewayClient stripeClient;

    @InjectMocks PaymentService paymentService;

    private PaymentRequest validRequest;
    private Payment savedPayment;

    @BeforeEach
    void setUp() {
        validRequest = PaymentRequest.builder()
                .accountId("acc-001")
                .amount(BigDecimal.valueOf(250))
                .currency("USD")
                .gateway("STRIPE")
                .externalReference("ext-ref-001")
                .build();

        savedPayment = Payment.builder()
                .id("pay-001")
                .accountId("acc-001")
                .amount(BigDecimal.valueOf(250))
                .currency("USD")
                .gateway("STRIPE")
                .externalReference("ext-ref-001")
                .status(Payment.PaymentStatus.INITIATED)
                .retryCount(0)
                .build();
    }

    @Test
    void initiatePayment_success() {
        when(paymentRepository.save(any())).thenReturn(savedPayment);
        when(gatewayClientFactory.getClient("STRIPE")).thenReturn(stripeClient);
        when(stripeClient.process(any())).thenReturn("stripe_txn_abc123");

        Payment completed = Payment.builder()
                .id("pay-001").accountId("acc-001").amount(BigDecimal.valueOf(250))
                .currency("USD").gateway("STRIPE").externalReference("ext-ref-001")
                .status(Payment.PaymentStatus.COMPLETED).gatewayTransactionId("stripe_txn_abc123")
                .retryCount(0).build();
        when(paymentRepository.save(any())).thenReturn(savedPayment).thenReturn(completed);

        var response = paymentService.initiatePayment(validRequest);

        assertThat(response).isNotNull();
        verify(stripeClient).process(any());
        verify(paymentRepository, times(2)).save(any());
    }

    @Test
    void getPaymentById_notFound_throws() {
        when(paymentRepository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getPaymentById("unknown"))
                .isInstanceOf(com.banking.payment.exception.PaymentNotFoundException.class);
    }
}

