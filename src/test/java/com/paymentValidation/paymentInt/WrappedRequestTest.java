package com.paymentValidation.paymentInt;

import com.paymentValidation.paymentInt.security.WrappedRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class WrappedRequestTest {
    @Test
    void replaysOriginalBytesAndTextAfterSignatureRead() throws IOException {
        var request = new MockHttpServletRequest();
        String json = "{\"name\":\"Café\"}";
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        request.setContent(bytes);
        var wrapped = new WrappedRequest(request);
        assertEquals(json, wrapped.getBody());
        byte[] returnedBody = wrapped.getBody().getBytes(StandardCharsets.UTF_8);
        returnedBody[0] = 0;
        assertArrayEquals(bytes, wrapped.getInputStream().readAllBytes());
        assertEquals(json, wrapped.getReader().readLine());
    }

   

    @Test
    void tracksEachServletStreamIndependently() throws IOException {
        var request = new MockHttpServletRequest();
        request.setContent(new byte[] {1, 2, 3});
        var wrapped = new WrappedRequest(request);
        var stream = wrapped.getInputStream();
        assertTrue(stream.isReady());
        assertFalse(stream.isFinished());
        assertEquals(1, stream.read());
        assertEquals(2, stream.available());
        assertEquals(2, stream.read(new byte[2], 0, 2));
        assertTrue(stream.isFinished());
        assertEquals(-1, stream.read());
        assertEquals(3, wrapped.getInputStream().available());
    }

    @Test
    void enforcesOneMiBLimit() throws IOException {
        var request = new MockHttpServletRequest();
        request.setContent(new byte[1024 * 1024]);
        assertEquals(1024 * 1024, new WrappedRequest(request).getBody().length());
        var oversized = new MockHttpServletRequest();
        oversized.setContent(new byte[1024 * 1024 + 1]);
        assertThrows(Exception.class, () -> new WrappedRequest(oversized));
    }
}
