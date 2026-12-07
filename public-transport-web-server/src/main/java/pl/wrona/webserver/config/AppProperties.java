package pl.wrona.webserver.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String publicUrl) {

    public String loginUrl() {
        return publicBase() + "/#/signin";
    }

    public String accountConfirmationUrl(String token) {
        return publicBase() + "/#/register/confirm?token=" + token;
    }

    private String publicBase() {
        String base = publicUrl == null ? "" : publicUrl.strip();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }
}
