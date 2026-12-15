package be.stepire.scoreservice.dto;

import java.security.PrivateKey;

/**
 * Wat we uit het sleutelbestand van het Firebase-serviceaccount nodig hebben.
 *
 * @param projectId het Firebase-project
 * @param clientEmail e-mailadres van het serviceaccount
 * @param privateKey de privésleutel (RSA)
 * @param tokenUri waar we een toegangstoken vragen
 */
public record FcmCredentials(
    String projectId, String clientEmail, PrivateKey privateKey, String tokenUri) {}
