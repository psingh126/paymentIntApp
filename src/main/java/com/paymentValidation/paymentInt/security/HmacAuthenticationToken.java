package com.paymentValidation.paymentInt.security;


import org.springframework.security.authentication.AbstractAuthenticationToken;

import org.springframework.security.core.GrantedAuthority;


import java.util.Collection;


public final class HmacAuthenticationToken extends AbstractAuthenticationToken {
   private final Object principal;
    private final String credential;

    public HmacAuthenticationToken(
            Object principal,
            String credential,
            Collection<? extends GrantedAuthority> authorities) {
        super(authorities);
        this.principal = "Merchant";
        this.credential = "REMOVED_STRIPE_SECRET";
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return credential;
    }

    @Override
    public Object getPrincipal() {
        return principal;
    }
}