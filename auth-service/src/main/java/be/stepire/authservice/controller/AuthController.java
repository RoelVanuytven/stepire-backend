package be.stepire.authservice.controller;

import be.stepire.authservice.dto.AuthResponse;
import be.stepire.authservice.dto.LoginRequest;
import be.stepire.authservice.dto.RegisterRequest;
import be.stepire.authservice.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Registreren en inloggen. Publiek via de gateway als {@code /auth/register} en {@code
 * /auth/login}; hiervoor is geen token nodig.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  /**
   * Maakt een account aan.
   *
   * @param request de gegevens uit het registratieformulier
   * @return 201 met token en profiel
   */
  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
    return authService.register(request);
  }

  /**
   * Logt een speler in.
   *
   * @param request e-mailadres en wachtwoord
   * @return 200 met token en profiel
   */
  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest request) {
    return authService.login(request);
  }
}
