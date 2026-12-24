package com.example.barber.security;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
public class JwtConfig {

    public static final String CLAIM_TYPE = "type";
    public static final String CLAIM_ROLE = "role";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";


    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret){
        byte[] bytes;
        try{
            bytes = Base64.getDecoder().decode(secret.trim());

        }catch(IllegalArgumentException e){
            throw new IllegalArgumentException("app.jwt.secret phải là chuỗi base64", e);
        }

        if(bytes.length < 32){
            throw new IllegalStateException("app.jwt.secret phải dài tối thiểu 32byte (HS256)");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    
    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwSecretKey){
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwSecretKey));
    }
    /**
     * Decoder cho resource server (header Authorization: Bearer ...).
     * Chỉ chấp nhận access token: refresh token dùng làm Bearer sẽ bị từ chối.
     */


    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwSecretKey){
        return decoderFor(jwSecretKey, TYPE_ACCESS);
    }


    // 
    static NimbusJwtDecoder decoderFor(SecretKey key, String type){
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(),
                new JwtClaimValidator<String>(CLAIM_TYPE, type::equals)
        ));
        return decoder;
    }


}
