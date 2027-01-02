package com.paymentValidation.paymentInt.security;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Buffers the payment body once for synchronous HMAC validation and MVC binding. */
public final class WrappedRequest extends HttpServletRequestWrapper {
    private static final int MAX_BODY_BYTES = 1024 * 1024; // 1 MiB

    private final byte[] buffer;

    public WrappedRequest(HttpServletRequest req) throws IOException {
        super(req);
        // Read InputStream and store its content in a buffer, enforcing the size limit.
        InputStream is = req.getInputStream();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int read;
        while ((read = is.read(buf)) > 0) {
            if (baos.size() + read > MAX_BODY_BYTES) {
                throw new IOException("Request body exceeds the 1 MiB limit");
            }
            baos.write(buf, 0, read);
        }
        this.buffer = baos.toByteArray();
    }

    @Override
    public ServletInputStream getInputStream() {
        // Each call gets an independent stream over the same buffered bytes.
        return new BufferedServletInputStream(new ByteArrayInputStream(this.buffer));
    }

    public String getBody() throws IOException {
        // Return the exact buffered bytes so HMAC verification sees the same payload as MVC binding.
        return new String(this.buffer, StandardCharsets.UTF_8);
    }

    private static final class BufferedServletInputStream extends ServletInputStream {
        private final ByteArrayInputStream bais;

        BufferedServletInputStream(ByteArrayInputStream bais) {
            this.bais = bais;
        }

        @Override
        public int available() {
            return this.bais.available();
        }

        @Override
        public int read() {
            return this.bais.read();
        }

        @Override
        public int read(byte[] buf, int off, int len) {
            return this.bais.read(buf, off, len);
        }

        @Override
        public boolean isFinished() {
            return this.bais.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener readListener) {
            throw new UnsupportedOperationException();
        }
    }

    @Override
    public BufferedReader getReader() throws IOException {
        return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
    }
}
