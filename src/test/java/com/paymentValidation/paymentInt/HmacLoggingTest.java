package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.service.impl.HmacSHAImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(OutputCaptureExtension.class)
class HmacLoggingTest {
    @Test
    void masksGeneratedSignatureByDefault(CapturedOutput output) {
        var service = new HmacSHAImpl("test-only");
        String signature = service.generateHmacSHA("sample-payment");
        assertTrue(service.verifyHmacSHA("sample-payment", signature));
        assertTrue(output.getAll().contains("signature=" + signature.substring(0, 8) + "..."));
        assertTrue(output.getAll().contains("verification succeeded"));
        assertFalse(output.getAll().contains(signature));
        assertFalse(output.getAll().contains("sample-payment"));
    }

    @Test
    void fullLoggingNeverDisclosesExpectedSignatureOnFailure(CapturedOutput output) {
        var service = new HmacSHAImpl("test-only");
        ReflectionTestUtils.setField(service, "logFullSignature", true);
        assertFalse(service.verifyHmacSHA("sample-payment", "invalid-signature"));
        assertTrue(output.getAll().contains("verification failed"));
        assertFalse(output.getAll().contains("signature="));
        assertFalse(output.getAll().contains("invalid-signature"));
        String signature = service.generateHmacSHA("sample-payment");
        assertTrue(output.getAll().contains("signature=" + signature));
    }
}
