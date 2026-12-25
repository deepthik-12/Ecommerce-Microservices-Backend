package com.ecommerce.product.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    private String secret;
    private boolean allowEphemeralKey = false;

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public boolean isAllowEphemeralKey() { return allowEphemeralKey; }
    public void setAllowEphemeralKey(boolean allowEphemeralKey) { this.allowEphemeralKey = allowEphemeralKey; }
}
