package dev.luisbarros.urlshortener.authorizer;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.SignedJWT;

import java.net.URI;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CognitoAuthorizer implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final String USER_POOL_ID_ENV = "USER_POOL_ID";
    private static final String REGION_ENV = "AWS_REGION";

    private final String userPoolId;
    private final String region;
    private final JWKCache jwkCache;

    public CognitoAuthorizer() {
        this.userPoolId = requireEnv(USER_POOL_ID_ENV);
        this.region = requireEnv(REGION_ENV);
        String jwksUri = "https://cognito-idp." + region + ".amazonaws.com/" + userPoolId + "/.well-known/jwks.json";
        this.jwkCache = new JWKCache(jwksUri);
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> event, Context context) {
        try {
            String token = extractToken(event);
            if (token == null) {
                return generatePolicy("unauthorized", "Deny", getMethodArn(event));
            }

            SignedJWT jwt = SignedJWT.parse(token);
            validateToken(jwt);

            String sub = jwt.getJWTClaimsSet().getSubject();
            String cognitoUsername = jwt.getJWTClaimsSet().getStringClaim("cognito:username");
            String email = jwt.getJWTClaimsSet().getStringClaim("email");

            Map<String, Object> response = new HashMap<>();
            response.put("principalId", sub);
            response.put("policyDocument", generatePolicyDocument("Allow", getMethodArn(event)));
            response.put("context", Map.of(
                "userId", sub,
                "username", cognitoUsername != null ? cognitoUsername : "",
                "email", email != null ? email : ""
            ));

            return response;
        } catch (Exception e) {
            context.getLogger().log("Authorization failed: " + e.getMessage());
            return generatePolicy("unauthorized", "Deny", getMethodArn(event));
        }
    }

    private String extractToken(Map<String, Object> event) {
        @SuppressWarnings("unchecked")
        Map<String, String> headers = (Map<String, String>) event.get("headers");
        if (headers == null) {
            return null;
        }

        String authHeader = headers.get("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        return headers.get("authorization");
    }

    private void validateToken(SignedJWT jwt) throws Exception {
        JWK jwk = jwkCache.getJWK(jwt.getHeader().getKeyID());
        JWSVerifier verifier = new RSASSAVerifier((RSAKey) jwk);
        if (!jwt.verify(verifier)) {
            throw new Exception("Invalid JWT signature");
        }

        Date now = new Date();
        if (jwt.getJWTClaimsSet().getExpirationTime().before(now)) {
            throw new Exception("Token expired");
        }

        String issuer = jwt.getJWTClaimsSet().getIssuer();
        String expectedIssuer = "https://cognito-idp." + region + ".amazonaws.com/" + userPoolId;
        if (!issuer.equals(expectedIssuer)) {
            throw new Exception("Invalid issuer");
        }

        String tokenUse = jwt.getJWTClaimsSet().getStringClaim("token_use");
        if (!"access".equals(tokenUse) && !"id".equals(tokenUse)) {
            throw new Exception("Invalid token use");
        }
    }

    private Map<String, Object> generatePolicyDocument(String effect, String resource) {
        Map<String, Object> policy = new HashMap<>();
        policy.put("Version", "2012-10-17");
        policy.put("Statement", List.of(
            Map.of(
                "Action", "execute-api:Invoke",
                "Effect", effect,
                "Resource", resource
            )
        ));
        return policy;
    }

    private Map<String, Object> generatePolicy(String principalId, String effect, String resource) {
        Map<String, Object> response = new HashMap<>();
        response.put("principalId", principalId);
        response.put("policyDocument", generatePolicyDocument(effect, resource));
        return response;
    }

    @SuppressWarnings("unchecked")
    private String getMethodArn(Map<String, Object> event) {
        @SuppressWarnings("unchecked")
        Map<String, Object> requestContext = (Map<String, Object>) event.get("requestContext");
        return (String) event.get("methodArn");
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required environment variable: " + name);
        }
        return value;
    }

    private static class JWKCache {
        private final Map<String, JWK> cache = new ConcurrentHashMap<>();
        private volatile long lastRefresh = 0;
        private static final long CACHE_TTL_MS = 3600000;
        private final String jwksUri;

        public JWKCache(String jwksUri) {
            this.jwksUri = jwksUri;
        }

        public JWK getJWK(String kid) throws Exception {
            if (cache.isEmpty() || System.currentTimeMillis() - lastRefresh > CACHE_TTL_MS) {
                refreshCache();
            }

            JWK jwk = cache.get(kid);
            if (jwk == null) {
                refreshCache();
                jwk = cache.get(kid);
            }

            if (jwk == null) {
                throw new Exception("JWK not found for kid: " + kid);
            }

            return jwk;
        }

        private synchronized void refreshCache() throws Exception {
            JWKSet jwkSet = JWKSet.load(new URI(jwksUri).toURL());
            for (JWK jwk : jwkSet.getKeys()) {
                cache.put(jwk.getKeyID(), jwk);
            }
            lastRefresh = System.currentTimeMillis();
        }
    }
}
