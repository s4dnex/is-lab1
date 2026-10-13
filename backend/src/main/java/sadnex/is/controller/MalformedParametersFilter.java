package sadnex.is.controller;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import sadnex.is.exception.MalformedParametersException;

import java.io.IOException;

/**
 * Rejects requests whose parameters cannot be decoded. The servlet container decodes them
 * lazily and fails wherever they are first read, which would otherwise surface as a server error.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MalformedParametersFilter extends OncePerRequestFilter {
    private final HandlerExceptionResolver exceptionResolver;

    public MalformedParametersFilter(
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            request.getParameterNames();
        } catch (RuntimeException e) {
            exceptionResolver.resolveException(request, response, null, new MalformedParametersException(e));
            return;
        }
        filterChain.doFilter(request, response);
    }
}
