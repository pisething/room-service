package com.piseth.java.school.roomservice.config;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
@Configuration
public class CorsConfig {
	
	@Value("${cors.path-pattern:/api/**}")
	  private String pathPattern;

	  @Value("${cors.allowed-origins}")
	  private List<String> allowedOrigins;            // YAML arrays bind directly → no split/trim

	  @Value("${cors.allowed-origin-patterns:}")
	  private List<String> allowedOriginPatterns;     // optional, for wildcard subdomains

	  @Value("${cors.allowed-methods:GET,POST,PUT,PATCH,DELETE,OPTIONS}")
	  private List<String> allowedMethods;

	  @Value("${cors.allowed-headers:Authorization,Content-Type,X-Requested-With}")
	  private List<String> allowedHeaders;

	  @Value("${cors.exposed-headers:Location,X-Total-Count}")
	  private List<String> exposedHeaders;

	  @Value("${cors.allow-credentials:true}")
	  private boolean allowCredentials;

	  @Value("${cors.max-age:3600}")
	  private long maxAge;



	  @Bean
	  public CorsWebFilter corsWebFilter() {
	    CorsConfiguration cfg = new CorsConfiguration();

	    // Prefer exact origins in prod
	    if (allowedOrigins != null && !allowedOrigins.isEmpty()) {
	      cfg.setAllowedOrigins(allowedOrigins);
	    }
	    // If you need wildcard subdomains, use patterns (e.g., https://*.yourdomain.com)
	    if (allowedOriginPatterns != null && !allowedOriginPatterns.isEmpty()) {
	      cfg.setAllowedOriginPatterns(allowedOriginPatterns);
	    }

	    cfg.setAllowedMethods(allowedMethods);
	    cfg.setAllowedHeaders(allowedHeaders);
	    //cfg.setExposedHeaders(exposedHeaders);
	    cfg.setAllowCredentials(allowCredentials);
	    //cfg.setMaxAge(maxAge);
	    System.out.println("=====");
	    System.out.println(allowedOrigins);

	    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
	    source.registerCorsConfiguration(pathPattern, cfg);
	    return new CorsWebFilter(source);
	  }
/*	
  @Bean
  CorsWebFilter corsWebFilter() {
    CorsConfiguration config = new CorsConfiguration();
    config.addAllowedOrigin("http://localhost:4200");
    config.addAllowedMethod("*");
    config.addAllowedHeader("*");
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return new CorsWebFilter(source);
  }
  */
}