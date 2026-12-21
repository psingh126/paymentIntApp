package com.paymentValidation.paymentInt.security;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Buffers the payment body once for synchronous HMAC validation and MVC binding. */
public final class WrappedRequest extends HttpServletRequestWrapper {
    private static final int MAX_BODY_BYTES = 1024 * 1024;
    private final byte[] body;

    public WrappedRequest(HttpServletRequest request) throws IOException {
        super(request);
        var input = new BufferedInputStream(request.getInputStream());
        body = input.readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new BodyTooLargeException();
        }
    }

    public byte[] getBody() {
        return body.clone();
    }

    @Override
    public BufferedReader getReader() throws IOException {
        String encoding = getCharacterEncoding();
        return new BufferedReader(new InputStreamReader(getInputStream(),
                encoding == null ? StandardCharsets.UTF_8.name() : encoding));
    }

    @Override
    public ServletInputStream getInputStream() {
        return new BufferedServletInputStream(body);
    }

    private static final class BufferedServletInputStream extends ServletInputStream {
        private final ByteArrayInputStream input;

        private BufferedServletInputStream(byte[] body) {
            this.input = new ByteArrayInputStream(body);
        }

        @Override
        public int available() {
            return input.available();
        }

        @Override
        public int read() {
            return input.read();
        }

        @Override
        public int read(byte[] bytes, int offset, int length) {
            return input.read(bytes, offset, length);
        }

        @Override
        public boolean isFinished() {
            return input.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener) {
            throw new UnsupportedOperationException("Only synchronous reads are supported");
        }
    }

    public static final class BodyTooLargeException extends IOException {}
}
