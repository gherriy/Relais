package fr.gherriy.relais.api.cleapi;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import fr.gherriy.relais.api.compte.Compte;

@ExtendWith(MockitoExtension.class)
class AuthentificationCleApiServiceTest {

    private final GenerateurCleApi generateurCleApi = new GenerateurCleApi();
    private final CleGeneree generee = generateurCleApi.generer(Environnement.LIVE);
    private final Compte compte = new Compte("Mon projet", "dev@exemple.fr", "hash-bcrypt");
    private final CleApi cle =
            new CleApi(compte, "Site web", Environnement.LIVE, generee.prefixe(), generee.hash());

    @Mock
    private CleApiRepository cleApiRepository;

    private AuthentificationCleApiService service;

    @BeforeEach
    void preparer() {
        service = new AuthentificationCleApiService(cleApiRepository, generateurCleApi);
    }

    @Test
    void doitReconnaitreUneCleActiveEtMarquerSonUtilisation() {
        when(cleApiRepository.findByHashAndRevoqueeLeIsNull(generee.hash())).thenReturn(Optional.of(cle));
        when(cleApiRepository.marquerUtilisee(eq(cle.getId()), any())).thenReturn(1);

        Optional<CleApiAuthentifiee> resultat = service.authentifier(generee.valeur());

        assertThat(resultat).contains(new CleApiAuthentifiee(cle.getId(), compte.getId(), Environnement.LIVE));
    }

    @Test
    void doitRefuserUneCleInconnueOuRevoquee() {
        when(cleApiRepository.findByHashAndRevoqueeLeIsNull(any())).thenReturn(Optional.empty());

        assertThat(service.authentifier("rl_live_inconnue")).isEmpty();

        verify(cleApiRepository, never()).marquerUtilisee(any(), any());
    }

    @Test
    void doitRefuserUneCleRevoqueePendantLaVerification() {
        when(cleApiRepository.findByHashAndRevoqueeLeIsNull(generee.hash())).thenReturn(Optional.of(cle));
        when(cleApiRepository.marquerUtilisee(eq(cle.getId()), any())).thenReturn(0);

        assertThat(service.authentifier(generee.valeur())).isEmpty();
    }
}
