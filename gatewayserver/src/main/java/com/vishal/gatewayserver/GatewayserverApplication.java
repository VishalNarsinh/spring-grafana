package com.vishal.gatewayserver;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.LocalDateTime;

@SpringBootApplication
public class GatewayserverApplication {

	public static final String X_RESPONSE_TIME = "X-Response-Time";
	public static final String SEGMENT = "/${segment}";

	public static void main(String[] args) {
		SpringApplication.run(GatewayserverApplication.class, args);
	}

	@Bean
	public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
		return builder.routes()
				.route(p -> p.path("/custom/accounts/**")
						.filters(f -> f.rewritePath("/custom/accounts/(?<segment>.*)", SEGMENT)
								.addResponseHeader(X_RESPONSE_TIME, LocalDateTime.now().toString())
								.circuitBreaker(config -> config.setName("accountsCircuitBreaker").setFallbackUri("forward:/contactSupport")))
						.uri("lb://ACCOUNTS"))

				.route(p -> p.path("/custom/cards/**")
						.filters(f -> f.rewritePath("/custom/cards/(?<segment>.*)", SEGMENT)
								.addResponseHeader(X_RESPONSE_TIME, LocalDateTime.now().toString())
								.requestRateLimiter(config -> config
										.setRateLimiter(redisRateLimiter())
										.setKeyResolver(hybridKeyResolver())
								)
						)
						.uri("lb://CARDS"))

				.route(p -> p.path("/custom/loans/**")
						.filters(f -> f.rewritePath("/custom/loans/(?<segment>.*)", SEGMENT)
								.addResponseHeader(X_RESPONSE_TIME, LocalDateTime.now().toString())
								.retry(retryConfig -> retryConfig.setRetries(3)
										.setMethods(HttpMethod.GET)
										.setBackoff(Duration.ofMillis(100), Duration.ofMillis(1000), 2, true)))
						.uri("lb://LOANS"))
				.build();
	}

	@Bean
	public Customizer<ReactiveResilience4JCircuitBreakerFactory> defaultCustomizer() {
		return factory -> factory.configureDefault(id -> new Resilience4JConfigBuilder(id).circuitBreakerConfig(CircuitBreakerConfig.ofDefaults())
				.timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(4)).build())
				.build());
	}

	@Bean
	public RedisRateLimiter redisRateLimiter() {
		return new RedisRateLimiter(1, 1, 1);
	}

	@Bean
	public KeyResolver hybridKeyResolver() {
		return exchange -> {
			String user = exchange.getRequest().getHeaders().getFirst("user");

			if (user != null && !user.isBlank()) {
				return Mono.just("user:" + user);
			}

			return Mono.just("ip:" + getClientIp(exchange));
		};
	}

	private String getClientIp(ServerWebExchange exchange) {
		String xForwardedFor = exchange.getRequest()
				.getHeaders()
				.getFirst("X-Forwarded-For");

		if (xForwardedFor != null && !xForwardedFor.isBlank()) {
			return xForwardedFor.split(",")[0].trim();
		}

		InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
		return remoteAddress != null
				? remoteAddress.getAddress().getHostAddress()
				: "unknown";
	}

}
