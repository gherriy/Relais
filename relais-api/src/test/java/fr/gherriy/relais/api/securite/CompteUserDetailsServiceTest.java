package fr.gherriy.relais.api.securite;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;

@ExtendWith(MockitoExtension.class)
class CompteUserDetailsServiceTest {

    @Mock
    private CompteRepository compteRepository;

    @InjectMocks
    private CompteUserDetailsService service;

    @Test
    void doitChargerLeCompteAvecSonIdCommeNomEtSonHash() {
        Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
        when(compteRepository.findByEmail("dev@exemple.fr")).thenReturn(Optional.of(compte));

        UserDetails utilisateur = service.loadUserByUsername("  Dev@Exemple.FR ");

        assertThat(utilisateur.getUsername()).isEqualTo(compte.getId().toString());
        assertThat(utilisateur.getPassword()).isEqualTo("hash-bcrypt");
    }

    @Test
    void doitSignalerUnEmailInconnu() {
        when(compteRepository.findByEmail("inconnu@exemple.fr")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("inconnu@exemple.fr"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
