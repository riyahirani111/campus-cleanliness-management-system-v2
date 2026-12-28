package edu.clean;
import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.crypto.SecretKey; import java.io.IOException; import java.util.*;

@Component class Jwt { final SecretKey key;
  Jwt(@Value("${app.jwt.secret}") String s){ key=Keys.hmacShaKeyFor(s.getBytes()); }
  String make(AppUser u){ return Jwts.builder().subject(u.email).claim("role",u.role.name()).claim("uid",u.id)
    .expiration(new Date(System.currentTimeMillis()+12*3600_000)).signWith(key).compact(); }
  Claims parse(String t){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(t).getPayload(); } }

@Component class JwtFilter extends OncePerRequestFilter { final Jwt jwt; JwtFilter(Jwt j){jwt=j;}
  protected void doFilterInternal(HttpServletRequest rq, HttpServletResponse rs, FilterChain c) throws ServletException, IOException {
    String h = rq.getHeader("Authorization");
    if(h!=null&&h.startsWith("Bearer ")) try { Claims cl=jwt.parse(h.substring(7));
      SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
        cl.get("uid",Long.class), null, List.of(new SimpleGrantedAuthority("ROLE_"+cl.get("role")))));
    } catch(JwtException ignored){}
    c.doFilter(rq,rs);} }

@Configuration @EnableMethodSecurity class SecurityConfig {
  @Bean PasswordEncoder enc(){ return new BCryptPasswordEncoder(); }
  @Bean SecurityFilterChain chain(HttpSecurity http, JwtFilter f) throws Exception {
    return http.csrf(c->c.disable()).cors(c->{}).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .authorizeHttpRequests(a->a.requestMatchers("/api/auth/**","/uploads/**","/error").permitAll()
        .requestMatchers(HttpMethod.GET,"/api/locations/**").permitAll().anyRequest().authenticated())
      .addFilterBefore(f, UsernamePasswordAuthenticationFilter.class).build(); } }
