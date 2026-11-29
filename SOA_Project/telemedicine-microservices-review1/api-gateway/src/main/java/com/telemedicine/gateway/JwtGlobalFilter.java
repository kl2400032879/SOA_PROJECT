package com.telemedicine.gateway;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;
import java.util.List;

@Component
public class JwtGlobalFilter implements GlobalFilter {
 private final SecretKey key;
 private final WebClient http;
 private final String patientServiceUrl;
 private final String practitionerServiceUrl;
 public JwtGlobalFilter(@Value("${jwt.secret}") String secret, WebClient.Builder webClientBuilder,
     @Value("${PATIENT_SERVICE_URL:http://localhost:8082}") String patientServiceUrl,
     @Value("${PRACTITIONER_SERVICE_URL:http://localhost:8083}") String practitionerServiceUrl){
   key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
   http=webClientBuilder.build();
   this.patientServiceUrl=patientServiceUrl;
   this.practitionerServiceUrl=practitionerServiceUrl;
 }
 public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain){
   String path=exchange.getRequest().getURI().getPath();
   if ("OPTIONS".equalsIgnoreCase(exchange.getRequest().getMethod().name())) return chain.filter(exchange);
   if(path.startsWith("/api/auth/") || path.startsWith("/swagger-ui/")
       || path.equals("/swagger-ui.html") || path.startsWith("/v3/api-docs")) return chain.filter(exchange);
   String h=exchange.getRequest().getHeaders().getFirst("Authorization");
   if(h==null || !h.startsWith("Bearer ")) return reject(exchange);
   try{
     Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(h.substring(7)).getPayload();
     Object userId=claims.get("userId");
     String role=claims.get("role",String.class);
     if(claims.getSubject()==null || claims.getSubject().isBlank() || role==null || role.isBlank()
         || !(userId instanceof Number) || claims.getExpiration()==null || !claims.getExpiration().after(new Date())) return reject(exchange);
     if (!ownsProfilePath(path, ((Number) userId).longValue(), role)) return rejectForbidden(exchange);
     if (!roleRouteAllowed(path, exchange.getRequest().getMethod().name(), role)) return rejectForbidden(exchange);
     if (path.startsWith("/api/appointments") && "GET".equalsIgnoreCase(exchange.getRequest().getMethod().name())) {
       return authorizeAppointmentRead(path, ((Number) userId).longValue(), role, claims.getSubject(), exchange, chain);
     }
     return forwardAuthenticated(exchange, chain, ((Number) userId).longValue(), role, claims.getSubject());
   }catch(Exception e){return reject(exchange);}
 }
 private Mono<Void> authorizeAppointmentRead(String path, long accountId, String role,
     String email, ServerWebExchange exchange, GatewayFilterChain chain) {
   Matcher scoped=Pattern.compile("^/api/appointments/(patient|practitioner)/(\\d+)$").matcher(path);
   if ("ADMIN".equals(role)) return forwardAuthenticated(exchange, chain, accountId, role, email);
   if (!scoped.matches()) return rejectForbidden(exchange);
   boolean patient = "patient".equals(scoped.group(1));
   String requiredRole = patient ? "PATIENT" : "PRACTITIONER";
   if (!requiredRole.equals(role)) return rejectForbidden(exchange);
   String resourceId = scoped.group(2);
   String profileUrl = (patient ? patientServiceUrl + "/api/patients/user/" : practitionerServiceUrl + "/api/practitioners/user/") + accountId;
   return http.get().uri(profileUrl).retrieve().bodyToMono(Map.class)
       .map(profile -> profile.get("id") instanceof Number id && id.longValue() == Long.parseLong(resourceId))
       .onErrorReturn(false)
       .flatMap(allowed -> allowed ? forwardAuthenticated(exchange, chain, accountId, role, email) : rejectForbidden(exchange));
 }
 private boolean roleRouteAllowed(String path, String method, String role) {
   if (path.equals("/api/patients/me")) return "PATIENT".equals(role) && List.of("GET", "POST", "PUT").contains(method);
   if (path.equals("/api/patients") || path.matches("^/api/patients/\\d+$")) return "ADMIN".equals(role);
   if (path.startsWith("/api/patients/") && !path.matches("^/api/patients/user/\\d+$")) return "ADMIN".equals(role);
   if (path.equals("/api/practitioners/me") || path.startsWith("/api/practitioners/me/")) return "PRACTITIONER".equals(role) && List.of("GET", "PUT").contains(method);
   if (path.matches("^/api/practitioners/\\d+/availability$") && "GET".equals(method)) return true;
   if (path.equals("/api/practitioners") || path.matches("^/api/practitioners/\\d+$")) {
     return "GET".equals(method) || "ADMIN".equals(role);
   }
   if (path.startsWith("/api/appointments")) {
     if ("GET".equals(method)) return "ADMIN".equals(role) || path.matches("^/api/appointments/(patient|practitioner)/\\d+$");
     if ("POST".equals(method)) return "ADMIN".equals(role) || "PATIENT".equals(role);
     if ("PUT".equals(method)) return "ADMIN".equals(role) || "PRACTITIONER".equals(role) || "PATIENT".equals(role);
     return "ADMIN".equals(role);
   }
   return true;
 }
 private Mono<Void> forwardAuthenticated(ServerWebExchange exchange, GatewayFilterChain chain, long userId, String role, String email) {
   var request = exchange.getRequest().mutate().headers(headers -> {
     headers.remove("X-Authenticated-User-Id");
     headers.remove("X-Authenticated-User-Role");
     headers.remove("X-Authenticated-User-Email");
     headers.set("X-Authenticated-User-Id", Long.toString(userId));
     headers.set("X-Authenticated-User-Role", role);
     headers.set("X-Authenticated-User-Email", email);
   }).build();
   return chain.filter(exchange.mutate().request(request).build());
 }
 private boolean ownsProfilePath(String path, long userId, String role) {
   Matcher patient=Pattern.compile("^/api/patients/user/(\\d+)$").matcher(path);
   if(patient.matches()) return "ADMIN".equals(role) || ("PATIENT".equals(role) && userId==Long.parseLong(patient.group(1)));
   Matcher practitioner=Pattern.compile("^/api/practitioners/user/(\\d+)$").matcher(path);
   if(practitioner.matches()) return "ADMIN".equals(role) || ("PRACTITIONER".equals(role) && userId==Long.parseLong(practitioner.group(1)));
   return true;
 }
 private Mono<Void> reject(ServerWebExchange e){
   e.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
   DataBuffer b=e.getResponse().bufferFactory().wrap("Invalid or missing JWT".getBytes(StandardCharsets.UTF_8));
   return e.getResponse().writeWith(Mono.just(b));
 }
 private Mono<Void> rejectForbidden(ServerWebExchange e){
   e.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
   DataBuffer b=e.getResponse().bufferFactory().wrap("Role is not allowed to access this profile".getBytes(StandardCharsets.UTF_8));
   return e.getResponse().writeWith(Mono.just(b));
 }
}
