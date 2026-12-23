package id.rizki.productmanagement.security;

import com.auth0.jwt.exceptions.JWTVerificationException;
import id.rizki.productmanagement.auth.entity.AppUser;
import id.rizki.productmanagement.auth.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final ApiSecurityError securityError;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository,
            ApiSecurityError securityError) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.securityError = securityError;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null) {
            filterChain.doFilter(request, response);
            return;
        }
        if (!header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            securityError.writeUnauthorized(request, response);
            return;
        }

        Integer userId;
        try {
            userId = jwtService.getUserId(header.substring(7));
        } catch (JWTVerificationException | IllegalArgumentException exception) {
            securityError.writeUnauthorized(request, response);
            return;
        }

        AppUser user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            securityError.writeUnauthorized(request, response);
            return;
        }

        var authentication = new UsernamePasswordAuthenticationToken(user.getId().toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }
}
