package com.cilove;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
@Configuration @EnableWebSecurity
public class SecurityConfig {
  @Bean SecurityFilterChain chain(HttpSecurity http, UserRepo users) throws Exception {
    http.csrf(c -> c.disable())
      .authorizeHttpRequests(a -> a
        .requestMatchers("/","/index.html","/logo.svg","/aws.css","/fonts/**","/img/**","/legal.html","/privacy.html","/terms.html","/api/auth/**").permitAll()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")
        .anyRequest().authenticated())
      .addFilterAfter(new SuspensionFilter(users), SecurityContextHolderFilter.class)
      .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives("default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; connect-src 'self' ws: wss:; media-src 'self' blob:; frame-ancestors 'none'")))
      .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
    return http.build();
  }
  @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
  @Bean AuthenticationManager authManager(AuthenticationConfiguration c) throws Exception { return c.getAuthenticationManager(); }
  @Bean UserDetailsService userDetailsService(UserRepo r){
    return email -> r.findByEmail(email.toLowerCase())
      .map(u -> User.withUsername(u.getEmail()).password(u.getPassword()).roles(u.getRole())
        .disabled(u.isSuspended() || !u.isEmailVerified()).build())
      .orElseThrow(() -> new UsernameNotFoundException(email));
  }
}
