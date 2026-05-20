package com.tfg.pixelpet.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tfg.pixelpet.model.Usuario;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@Profile("!nodb")
public class JwtService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> CLAIMS_TYPE = new TypeReference<>() {
    };

    private final String secret;
    private final long expirationMs;

    public JwtService(
        @Value("${app.security.jwt.secret}") String secret,
        @Value("${app.security.jwt.expiration-ms}") long expirationMs
    ) {
        this.secret = secret;
        this.expirationMs = expirationMs;
    }

    public String generarToken(Usuario usuario) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusMillis(expirationMs);

        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", usuario.getEmail());
        claims.put("userId", usuario.getId().toString());
        claims.put("username", usuario.getUsername());
        claims.put("role", usuario.getRole().name());
        claims.put("iat", issuedAt.getEpochSecond());
        claims.put("exp", expiresAt.getEpochSecond());

        String unsignedToken = encodeJson(header) + "." + encodeJson(claims);
        return unsignedToken + "." + firmar(unsignedToken);
    }

    public String obtenerEmail(String token) {
        return obtenerTexto(leerClaims(token), "sub");
    }

    public boolean esTokenValido(String token, UserDetails userDetails) {
        String email = obtenerEmail(token);
        return email.equals(userDetails.getUsername())
            && userDetails.isEnabled()
            && userDetails.isAccountNonLocked()
            && userDetails.isAccountNonExpired()
            && userDetails.isCredentialsNonExpired()
            && !estaExpirado(leerClaims(token));
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    private Map<String, Object> leerClaims(String token) {
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            throw new IllegalArgumentException("JWT con formato inválido.");
        }

        String unsignedToken = partes[0] + "." + partes[1];
        if (!firmaValida(unsignedToken, partes[2])) {
            throw new IllegalArgumentException("JWT con firma invalida.");
        }

        Map<String, Object> claims = decodeJson(partes[1]);
        if (estaExpirado(claims)) {
            throw new IllegalArgumentException("JWT expirado.");
        }

        return claims;
    }

    private boolean estaExpirado(Map<String, Object> claims) {
        long expiration = obtenerLong(claims, "exp");
        return Instant.now().getEpochSecond() >= expiration;
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            return BASE64_URL_ENCODER.encodeToString(OBJECT_MAPPER.writeValueAsBytes(value));
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo codificar el JWT.", exception);
        }
    }

    private Map<String, Object> decodeJson(String value) {
        try {
            byte[] decoded = BASE64_URL_DECODER.decode(value);
            return OBJECT_MAPPER.readValue(decoded, CLAIMS_TYPE);
        } catch (Exception exception) {
            throw new IllegalArgumentException("No se pudo leer el JWT.", exception);
        }
    }

    private String firmar(String unsignedToken) {
        return BASE64_URL_ENCODER.encodeToString(firmarBytes(unsignedToken));
    }

    private boolean firmaValida(String unsignedToken, String signature) {
        try {
            byte[] expected = firmarBytes(unsignedToken);
            byte[] received = BASE64_URL_DECODER.decode(signature);
            return MessageDigest.isEqual(expected, received);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private byte[] firmarBytes(String unsignedToken) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(key);
            return mac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException("No se pudo firmar el JWT.", exception);
        }
    }

    private String obtenerTexto(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }

        throw new IllegalArgumentException("JWT sin claim obligatorio: " + key);
    }

    private long obtenerLong(Map<String, Object> claims, String key) {
        Object value = claims.get(key);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            return Long.parseLong(text);
        }

        throw new IllegalArgumentException("JWT sin claim obligatorio: " + key);
    }
}
