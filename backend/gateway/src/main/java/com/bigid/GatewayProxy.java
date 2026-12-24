package com.bigid;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Enumeration;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GatewayProxy {

    private static final Set<String> HOP = Set.of(
            "connection", "keep-alive", "proxy-authenticate", "proxy-authorization",
            "te", "trailers", "transfer-encoding", "upgrade", "host", "content-length");

    private final String identity;
    private final String content;
    private final String social;
    private final String notification;

    public GatewayProxy(
            @Value("${bigid.services.identity}") String identity,
            @Value("${bigid.services.content}") String content,
            @Value("${bigid.services.social}") String social,
            @Value("${bigid.services.notification}") String notification) {
        this.identity = identity;
        this.content = content;
        this.social = social;
        this.notification = notification;
    }

    @RequestMapping({"/api/**", "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**"})
    public void proxy(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getRequestURI();
        String query = request.getQueryString();
        String target = route(path) + path + (query == null ? "" : "?" + query);
        byte[] body = request.getInputStream().readAllBytes();
        HttpURLConnection connection = (HttpURLConnection) URI.create(target).toURL().openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(0);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestMethod(request.getMethod());
        connection.setDoInput(true);
        Enumeration<String> names = request.getHeaderNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            if (!HOP.contains(name.toLowerCase(Locale.ROOT))) {
                connection.setRequestProperty(name, request.getHeader(name));
            }
        }
        if (body.length > 0) {
            connection.setDoOutput(true);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }
        }
        int status;
        try {
            status = connection.getResponseCode();
        } catch (IOException ex) {
            response.sendError(502);
            return;
        }
        response.setStatus(status);
        connection.getHeaderFields().forEach((name, values) -> {
            if (name == null || HOP.contains(name.toLowerCase(Locale.ROOT))) {
                return;
            }
            for (String value : values) {
                response.addHeader(name, value);
            }
        });
        if (path.startsWith("/api/v1/live")) {
            response.setHeader("Cache-Control", "no-cache");
            response.setHeader("X-Accel-Buffering", "no");
        }
        InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        if (input == null) {
            return;
        }
        try (input; OutputStream output = response.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
                output.flush();
            }
        } finally {
            connection.disconnect();
        }
    }

    private String route(String path) {
        if (path.startsWith("/actuator")) {
            return content;
        }
        if (path.startsWith("/api/v1/auth")
                || path.equals("/api/v1/users/me")
                || path.startsWith("/api/v1/users/me/password")
                || path.startsWith("/api/v1/users/me/avatar")
                || path.startsWith("/api/v1/users/me/onboarding")
                || path.startsWith("/api/v1/users/me/alerts")
                || path.matches("/api/v1/users/[^/]+")) {
            return identity;
        }
        if (path.startsWith("/api/v1/users/me/connections")
                || path.startsWith("/api/v1/users/me/connection-requests")
                || path.startsWith("/api/v1/conversations")
                || path.startsWith("/api/v1/collections")
                || path.matches("/api/v1/users/[^/]+/(follow|mute|block|relation|connect|followers|following).*")) {
            return social;
        }
        if (path.startsWith("/api/v1/notifications") || path.startsWith("/api/v1/live")) {
            return notification;
        }
        return content;
    }
}
