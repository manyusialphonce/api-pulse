package com.apipulse.auth;

import jakarta.validation.Valid; import jakarta.validation.constraints.Email; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus; import org.springframework.security.authentication.BadCredentialsException; import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
 record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min=12,max=72) String password) {}
 record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}
 private final UserRepository users; private final PasswordEncoder encoder; private final JwtService jwt;
 public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt){this.users=users;this.encoder=encoder;this.jwt=jwt;}
 @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) Map<String,Object> register(@Valid @RequestBody RegisterRequest body){
  String email=body.email().trim().toLowerCase(); if(users.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
  AppUser user=users.save(new AppUser(email,encoder.encode(body.password()))); return Map.of("token",jwt.issue(user.getId(),user.getEmail()),"user",Map.of("id",user.getId(),"email",user.getEmail()));
 }
 @PostMapping("/login") Map<String,Object> login(@Valid @RequestBody LoginRequest body){
  AppUser user=users.findByEmailIgnoreCase(body.email().trim()).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
  if(!encoder.matches(body.password(),user.getPasswordHash())) throw new BadCredentialsException("Invalid credentials");
  return Map.of("token",jwt.issue(user.getId(),user.getEmail()),"user",Map.of("id",user.getId(),"email",user.getEmail()));
 }
}
