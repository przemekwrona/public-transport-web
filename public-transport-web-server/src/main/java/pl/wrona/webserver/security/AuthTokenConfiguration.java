package pl.wrona.webserver.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

@Configuration
@EnableConfigurationProperties(AuthTokenProperties.class)
class AuthTokenConfiguration {

    @Bean
    JwtEncoder jwtEncoder(AuthTokenProperties properties) {
        return AuthTokens.encoder(properties);
    }

    @Bean
    JwtDecoder jwtDecoder(AuthTokenProperties properties) {
        return AuthTokens.decoder(properties);
    }
}
