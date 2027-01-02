package com.paymentValidation.paymentInt;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.paymentValidation.paymentInt.exception.ValidationException;
import com.paymentValidation.paymentInt.service.impl.HmacSHAImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(OutputCaptureExtension.class)
class HmacLoggingTest {
    private final Logger logger = (Logger) LoggerFactory.getLogger(HmacSHAImpl.class);
    private Level originalLevel;

    @BeforeEach
    void useInfoLevel() {
        originalLevel = logger.getLevel();
        logger.setLevel(Level.INFO);
    }

    @AfterEach
    void restoreLogLevel() {
        logger.setLevel(originalLevel);
    }

    @Test
    void debugLogsBothSignaturesBeforeRejectingMismatch(CapturedOutput output) {
        logger.setLevel(Level.DEBUG);
        var service = new HmacSHAImpl();
        service.secretKey = "test-only";
        String expected = service.generateSignature("sample-payment");

        assertThrows(ValidationException.class,
                () -> service.verifySignature("sample-payment", "signature"));

        assertTrue(output.getAll().contains("Expected HMAC signature: " + expected));
        assertTrue(output.getAll().contains("Incoming HMAC signature: signature"));
        assertFalse(output.getAll().contains("sample-payment"));
        assertFalse(output.getAll().contains("test-only"));
    }

    @Test
    void verificationDoesNotLogTheSignatureOrPayload(CapturedOutput output) {
        var service = new HmacSHAImpl();
        service.secretKey = "test-only";
        String signature = service.generateSignature("sample-payment");
        assertDoesNotThrow(() -> service.verifySignature("sample-payment", signature));
        assertFalse(output.getAll().contains(signature.substring(0, 8)));
        assertTrue(output.getAll().contains("verification succeeded"));
        assertFalse(output.getAll().contains(signature));
        assertFalse(output.getAll().contains("sample-payment"));
    }

    @Test
    void mismatchDoesNotDiscloseEitherSignature(CapturedOutput output) {
        var service = new HmacSHAImpl();
        service.secretKey = "test-only";
        String expected = service.generateSignature("sample-payment");
        var error = assertThrows(ValidationException.class,
                () -> service.verifySignature("sample-payment", "invalid-signature"));
        assertEquals("10008", error.getErrorCode());
        assertTrue(output.getAll().contains("verification failed"));
        assertFalse(output.getAll().contains("signature="));
        assertFalse(output.getAll().contains("invalid-signature"));
        assertFalse(output.getAll().contains(expected));
        assertFalse(output.getAll().contains("sample-payment"));
    }
}
