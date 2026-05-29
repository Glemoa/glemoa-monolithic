package hyunsub.glemoa.global.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    @Value("${jwt.secretKey}")
    private String secretKey;

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    private final List<String> ALLOWED_PATHS = List.of(
            "/glemoa-member/member/doSave",
            "/glemoa-member/member/doLogin",
            "/glemoa-member/member/google/doLogin",
            "/glemoa-member/member/kakao/doLogin",
            "/glemoa-member/member/refreshToken",
            "/glemoa-reader/recent-posts",
            "/glemoa-reader/today-recommended-posts",
            "/glemoa-reader/today-view-count-posts",
            "/glemoa-reader/search-posts",
            "/glemoa-reader/search-today-recommended-posts",
            "/glemoa-reader/search-today-view-count-posts",
            "/glemoa-view-count-rank/ranks/daily",
            "/glemoa-view-count-rank/views/**",
            "/glemoa-reader/post/**"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();

        if (ALLOWED_PATHS.stream().anyMatch(allowed -> pathMatcher.match(allowed, path))) {
            filterChain.doFilter(request, response);
            return;
        }

        String bearerToken = request.getHeader("Authorization");

        try {
            if (bearerToken == null || !bearerToken.startsWith("Bearer ")) {
                throw new IllegalArgumentException("토큰이 없거나 형식이 올바르지 않습니다.");
            }

            String accessToken = bearerToken.substring(7);

            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(accessToken)
                    .getBody();

            String userId = claims.getSubject();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);

            log.info("{} : 로그인이 필요한 페이지 접속", userId);

            HttpServletRequest mutatedRequest = new HeaderMutatingRequestWrapper(request, userId, email, role);
            filterChain.doFilter(mutatedRequest, response);

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }

    private static class HeaderMutatingRequestWrapper extends HttpServletRequestWrapper {

        private final Map<String, String> additionalHeaders;

        public HeaderMutatingRequestWrapper(HttpServletRequest request, String userId, String email, String role) {
            super(request);
            additionalHeaders = new HashMap<>();
            additionalHeaders.put("X-User-Id", userId);
            additionalHeaders.put("X-User-Email", email);
            additionalHeaders.put("X-User-Role", role);
        }

        @Override
        public String getHeader(String name) {
            if (additionalHeaders.containsKey(name)) {
                return additionalHeaders.get(name);
            }
            return super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            List<String> names = Collections.list(super.getHeaderNames());
            names.addAll(additionalHeaders.keySet());
            return Collections.enumeration(names);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (additionalHeaders.containsKey(name)) {
                return Collections.enumeration(List.of(additionalHeaders.get(name)));
            }
            return super.getHeaders(name);
        }
    }
}
