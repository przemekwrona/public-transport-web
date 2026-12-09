package pl.wrona.webserver;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;

@TestConfiguration
@ActiveProfiles("test")
public class WireMockConfig {

    static final WireMockServer GEOAPIFY = new WireMockServer(WireMockConfiguration.options()
            .dynamicPort()
            .usingFilesUnderDirectory("src/test/resources/wiremock/geoapify-client")
            .withRootDirectory("src/test/resources/wiremock/geoapify-client"));

    static {
        GEOAPIFY.start();
        Runtime.getRuntime().addShutdownHook(new Thread(GEOAPIFY::stop));
    }

    static String geoapifyUrl() {
        return GEOAPIFY.baseUrl();
    }

    @Bean(destroyMethod = "")
    public WireMockServer mockGeoapifyClient() {
        return GEOAPIFY;
    }

}
