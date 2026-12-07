package pl.wrona.webserver.bussiness.registration;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;

@UtilityClass
public class HttpServletRequestUtils {

    private static final int MAX_IP_ADDRESS_LENGTH = 45;

    public String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank()
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr();
        if (ip == null || ip.isBlank()) {
            return "";
        }
        return ip.length() > MAX_IP_ADDRESS_LENGTH ? ip.substring(0, MAX_IP_ADDRESS_LENGTH) : ip;
    }
}
