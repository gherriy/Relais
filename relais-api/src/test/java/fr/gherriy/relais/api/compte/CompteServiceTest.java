package fr.gherriy.relais.api.compte;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.gherriy.relais.api.compte.dto.CompteResponse;

@ExtendWith(MockitoExtension.class)
class CompteServiceTest {

    @Mock
    private CompteRepository compteRepository;

    @InjectMocks
    private CompteService service;

    @Test
    void doitRenvoyerLeCompteDemandeSansSonMotDePasse() {
        Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
        when(compteRepository.findById(compte.getId())).thenReturn(Optional.of(compte));

        CompteResponse reponse = service.consulter(compte.getId());

        assertThat(reponse.id()).isEqualTo(compte.getId());
        assertThat(reponse.nomProjet()).isEqualTo("Mon projet");
        assertThat(reponse.email()).isEqualTo("dev@exemple.fr");
        assertThat(reponse.creeLe()).isEqualTo(compte.getCreeLe());
    }

    @Test
    void doitSignalerUnCompteIntrouvable() {
        UUID compteId = UUID.randomUUID();
        when(compteRepository.findById(compteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consulter(compteId)).isInstanceOf(CompteIntrouvableException.class);
    }
}
