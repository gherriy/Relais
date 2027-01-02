package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.cleapi.CleApiAuthentifiee;
import fr.gherriy.relais.api.cleapi.CleApiRepository;
import fr.gherriy.relais.api.commun.dto.PageResponse;
import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.compte.CompteRepository;
import fr.gherriy.relais.api.modele.ModeleRendu;
import fr.gherriy.relais.api.modele.ModeleService;
import fr.gherriy.relais.api.notification.dto.CreationNotificationRequest;
import fr.gherriy.relais.api.notification.dto.FiltresNotifications;
import fr.gherriy.relais.api.notification.dto.NotificationAccepteeResponse;
import fr.gherriy.relais.api.notification.dto.NotificationDetailResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResponse;
import fr.gherriy.relais.api.notification.dto.NotificationResumeResponse;
import fr.gherriy.relais.api.notification.dto.StatistiquesResponse;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final Sort PLUS_RECENTES_D_ABORD = Sort.by(Sort.Order.desc("creeLe"), Sort.Order.desc("id"));

    private final NotificationRepository notificationRepository;
    private final CompteRepository compteRepository;
    private final CleApiRepository cleApiRepository;
    private final TentativeRepository tentativeRepository;
    private final ModeleService modeleService;
    private final ApplicationEventPublisher evenements;

    public NotificationService(NotificationRepository notificationRepository, CompteRepository compteRepository,
            CleApiRepository cleApiRepository, TentativeRepository tentativeRepository, ModeleService modeleService,
            ApplicationEventPublisher evenements) {
        this.notificationRepository = notificationRepository;
        this.compteRepository = compteRepository;
        this.cleApiRepository = cleApiRepository;
        this.tentativeRepository = tentativeRepository;
        this.modeleService = modeleService;
        this.evenements = evenements;
    }

    /**
     * Enregistre la notification, puis annonce l'événement. La publication dans Kafka n'a lieu
     * qu'après le commit (voir PublicateurNotifications). Avec un modèle, c'est le texte final, variables
     * remplacées, qui est enregistré : relais-envoi n'a pas à connaître les modèles.
     */
    @Transactional
    public NotificationAccepteeResponse creer(CleApiAuthentifiee application, CreationNotificationRequest demande) {
        ModeleRendu message = demande.modele() == null
                ? new ModeleRendu(demande.sujet().trim(), demande.contenu())
                : modeleService.rendre(application.compteId(), demande.modele(), demande.variablesOuAucune());
        Compte compte = compteRepository.getReferenceById(application.compteId());
        CleApi cle = cleApiRepository.getReferenceById(application.cleId());
        Notification notification = notificationRepository.save(new Notification(compte, cle, demande.canal(),
                demande.destinataire().trim(), message.sujet(), message.contenu()));

        evenements.publishEvent(NotificationDemandee.depuis(notification));
        log.info("Notification acceptée : compteId={}, notificationId={}, canal={}",
                application.compteId(), notification.getId(), notification.getCanal());
        return NotificationAccepteeResponse.depuis(notification);
    }

    /**
     * Relance un envoi en échec : il repasse EN_ATTENTE et repart dans Kafka après le commit, avec une
     * numérotation qui continue celle des tentatives déjà faites (4, 5, 6 après un premier échec).
     */
    @Transactional
    public NotificationAccepteeResponse relancer(UUID compteId, UUID id) {
        if (notificationRepository.relancerSiEnEchec(id, compteId, Instant.now()) == 0) {
            throw notificationRepository.existsByIdAndCompteId(id, compteId)
                    ? new NotificationPasEnEchecException()
                    : new NotificationIntrouvableException();
        }
        Notification notification = notificationRepository.findByIdAndCompteId(id, compteId)
                .orElseThrow(NotificationIntrouvableException::new);
        int premierEssai = tentativeRepository.dernierNumero(id).orElse((short) 0) + 1;

        evenements.publishEvent(NotificationDemandee.depuis(notification, premierEssai));
        log.info("Envoi relancé : compteId={}, notificationId={}, premierEssai={}", compteId, id, premierEssai);
        return NotificationAccepteeResponse.depuis(notification);
    }

    /** Cherche la notification dans le compte de l'application : celle d'un autre compte est « introuvable ». */
    public NotificationResponse trouver(CleApiAuthentifiee application, UUID id) {
        return notificationRepository.findByIdAndCompteId(id, application.compteId())
                .map(NotificationResponse::depuis)
                .orElseThrow(NotificationIntrouvableException::new);
    }

    /** Détail d'un envoi pour le tableau de bord, chargé en une seule requête avec ses tentatives. */
    public NotificationDetailResponse detail(UUID compteId, UUID id) {
        return notificationRepository.findDetailByIdAndCompteId(id, compteId)
                .map(NotificationDetailResponse::depuis)
                .orElseThrow(NotificationIntrouvableException::new);
    }

    /** Liste paginée des envois du compte, filtrée par statut, canal et destinataire. */
    public PageResponse<NotificationResumeResponse> lister(UUID compteId, FiltresNotifications filtres,
            Pageable pageable) {
        // Le tri est imposé (plus récentes d'abord) : un tri demandé par le client est ignoré.
        Pageable plusRecentesDAbord = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                PLUS_RECENTES_D_ABORD);
        return PageResponse.depuis(notificationRepository.findAll(
                NotificationSpecifications.correspondant(compteId, filtres), plusRecentesDAbord),
                NotificationResumeResponse::depuis);
    }

    /** Chiffres des envois du compte créés depuis l'instant donné (minuit, heure locale du navigateur). */
    public StatistiquesResponse statistiques(UUID compteId, Instant depuis) {
        return StatistiquesResponse.depuis(notificationRepository.compterParStatut(compteId, depuis));
    }
}
