package fr.gherriy.relais.api.securite;

import java.util.List;
import java.util.Locale;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;

/**
 * Charge un compte par son email pour la connexion. Le nom de l'utilisateur
 * authentifié est l'id du compte, jamais l'email.
 */
@Service
@Transactional(readOnly = true)
public class CompteUserDetailsService implements UserDetailsService {

    private final CompteRepository compteRepository;

    public CompteUserDetailsService(CompteRepository compteRepository) {
        this.compteRepository = compteRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        Compte compte = compteRepository.findByEmail(emailNormalise)
                .orElseThrow(() -> new UsernameNotFoundException("Compte introuvable"));
        return User.withUsername(compte.getId().toString())
                .password(compte.getMotDePasseHash())
                .authorities(List.of())
                .build();
    }
}
