package ma.ensmarrakech.benchmark;

import java.io.IOException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.rest.core.config.RepositoryRestConfiguration;
import org.springframework.data.rest.webmvc.config.RepositoryRestConfigurer;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import ma.ensmarrakech.benchmark.catalogue.Category;
import ma.ensmarrakech.benchmark.catalogue.Item;

@Configuration
class RepositoryConfiguration extends OncePerRequestFilter implements RepositoryRestConfigurer {
    @Override
    public void configureRepositoryRestConfiguration(RepositoryRestConfiguration config, CorsRegistry cors) {
        config.exposeIdsFor(Item.class, Category.class);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getMethod().equals("GET") && request.getServletPath().equals("/items")
                && request.getParameter("categoryId") != null) {
            request.getRequestDispatcher("/items/search/findByCategoryId").forward(request, response);
            return;
        }
        chain.doFilter(request, response);
    }
}
