package fr.gherriy.relais.api.modele;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.modele.dto.ModeleRequest;
import fr.gherriy.relais.api.modele.dto.ModeleResponse;
import fr.gherriy.relais.api.notification.Canal;

@ExtendWith(MockitoExtension.class)
class ModeleServiceTest {

    @Mock
    private ModeleRepository modeleRepository;

    @Mock
    private CompteRepository compteRepository;

    @InjectMocks
    private ModeleService service;

    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final UUID compteId = compte.getId();
    private final Modele reset = new Modele(compte, "Réinitialiser le mot de passe", "reset-mot-de-passe",
            Canal.EMAIL, "{{prenom}}, réinitialisez votre mot de passe", "Bonjour {{prenom}}, voici le lien : {{lien}}");
    private final ModeleRequest demande = new ModeleRequest(" Bienvenue ", "bienvenue", Canal.EMAIL,
            " Bienvenue {{prenom}} ", "Merci {{prenom}} !");

    @Test
    void doitCreerLeModeleEtRenvoyerSesVariables() {
        when(compteRepository.getReferenceById(compteId)).thenReturn(compte);
        when(modeleRepository.save(any(Modele.class))).thenAnswer(appel -> appel.getArgument(0));

        ModeleResponse reponse = service.creer(compteId, demande);

        assertThat(reponse.nom()).isEqualTo("Bienvenue");
        assertThat(reponse.objet()).isEqualTo("Bienvenue {{prenom}}");
        assertThat(reponse.variables()).containsExactly("prenom");
    }

    @Test
    void doitRefuserUnCodeDejaUtiliseParLeCompte() {
        when(modeleRepository.existsByCompteIdAndCode(compteId, "bienvenue")).thenReturn(true);

        assertThatThrownBy(() -> service.creer(compteId, demande)).isInstanceOf(CodeModeleDejaUtiliseException.class);
        verify(modeleRepository, never()).save(any());
    }

    @Test
    void doitModifierTousLesChampsDuModele() {
        when(modeleRepository.findByIdAndCompteId(reset.getId(), compteId)).thenReturn(Optional.of(reset));

        ModeleResponse reponse = service.modifier(compteId, reset.getId(), demande);

        assertThat(reponse.code()).isEqualTo("bienvenue");
        assertThat(reset.getMessage()).isEqualTo("Merci {{prenom}} !");
    }

    @Test
    void doitRefuserDeModifierUnModeleDUnAutreCompte() {
        when(modeleRepository.findByIdAndCompteId(reset.getId(), compteId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.modifier(compteId, reset.getId(), demande))
                .isInstanceOf(ModeleIntrouvableException.class);
    }

    @Test
    void doitRemplacerLesVariablesDeLObjetEtDuMessage() {
        when(modeleRepository.findByCompteIdAndCode(compteId, "reset-mot-de-passe")).thenReturn(Optional.of(reset));

        ModeleRendu rendu = service.rendre(compteId, "reset-mot-de-passe",
                Map.of("prenom", "Karim", "lien", "https://exemple.fr/r/8k2"));

        assertThat(rendu.sujet()).isEqualTo("Karim, réinitialisez votre mot de passe");
        assertThat(rendu.contenu()).isEqualTo("Bonjour Karim, voici le lien : https://exemple.fr/r/8k2");
    }

    @Test
    void doitSignalerToutesLesVariablesManquantesEnUneFois() {
        when(modeleRepository.findByCompteIdAndCode(compteId, "reset-mot-de-passe")).thenReturn(Optional.of(reset));
        Map<String, String> valeurs = new HashMap<>();
        valeurs.put("prenom", null);

        assertThatThrownBy(() -> service.rendre(compteId, "reset-mot-de-passe", valeurs))
                .isInstanceOfSatisfying(VariablesManquantesException.class,
                        erreur -> assertThat(erreur.getVariables()).containsExactly("prenom", "lien"));
    }

    @Test
    void doitRefuserUnCodeInconnuPourLeCompte() {
        when(modeleRepository.findByCompteIdAndCode(compteId, "inconnu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rendre(compteId, "inconnu", Map.of()))
                .isInstanceOf(ModeleInconnuException.class);
    }

    @Test
    void doitRemplacerLesRetoursALaLigneVenusDUneVariableDansLObjet() {
        when(modeleRepository.findByCompteIdAndCode(compteId, "reset-mot-de-passe")).thenReturn(Optional.of(reset));

        ModeleRendu rendu = service.rendre(compteId, "reset-mot-de-passe",
                Map.of("prenom", "Karim\r\nBcc: pirate@exemple.fr", "lien", "https://exemple.fr"));

        assertThat(rendu.sujet()).isEqualTo("Karim Bcc: pirate@exemple.fr, réinitialisez votre mot de passe");
    }

    @Test
    void doitRefuserUnObjetTropLongUneFoisLesVariablesRemplacees() {
        when(modeleRepository.findByCompteIdAndCode(compteId, "reset-mot-de-passe")).thenReturn(Optional.of(reset));

        assertThatThrownBy(() -> service.rendre(compteId, "reset-mot-de-passe",
                Map.of("prenom", "a".repeat(250), "lien", "https://exemple.fr")))
                .isInstanceOf(ObjetTropLongException.class);
    }
}
