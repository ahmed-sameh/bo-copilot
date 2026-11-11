package com.bo.auth.api;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Public key set used by the gateway and every service to verify JWT signatures. */
@RestController
public class JwksController {

    private final JWKSet jwkSet;

    public JwksController(RSAKey rsaKey) {
        this.jwkSet = new JWKSet(rsaKey.toPublicJWK());
    }

    @GetMapping("/api/auth/.well-known/jwks.json")
    public Map<String, Object> keys() {
        return jwkSet.toJSONObject();
    }
}
