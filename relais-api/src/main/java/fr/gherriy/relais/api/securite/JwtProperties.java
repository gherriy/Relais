package fr.gherriy.relais.api.securite;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Validated
@ConfigurationProperties("relais.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "Le secret JWT doit contenir au moins 32 caractères") String secret,
        @NotNull Duration duree) {

    @Override
    public String toString() {
        return "JwtProperties[duree=" + duree + "]";
    }
}
