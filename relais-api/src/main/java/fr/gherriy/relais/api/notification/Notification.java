package fr.gherriy.relais.api.notification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import fr.gherriy.relais.api.cleapi.CleApi;
import fr.gherriy.relais.api.compte.Compte;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false)
    private Compte compte;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cle_api_id", nullable = false)
    private CleApi cleApi;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Canal canal;

    @Column(nullable = false, length = 320)
    private String destinataire;

    @Column(length = 255)
    private String sujet;

    @Column(nullable = false, columnDefinition = "text")
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutNotification statut;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Column(name = "mis_a_jour_le", nullable = false)
    private Instant misAJourLe;

    @OneToMany(mappedBy = "notification")
    @OrderBy("numero")
    private List<Tentative> tentatives = new ArrayList<>();

    protected Notification() {
        // requis par JPA
    }

    public Notification(Compte compte, CleApi cleApi, Canal canal, String destinataire, String sujet,
    String contenu) {
        this.id = UUID.randomUUID();
        this.compte = compte;
        this.cleApi = cleApi;
        this.canal = canal;
        this.destinataire = destinataire;
        this.sujet = sujet;
        this.contenu = contenu;
        this.statut = StatutNotification.EN_ATTENTE;
        this.creeLe = Instant.now();
        this.misAJourLe = this.creeLe;
    }

    void marquerEnvoyee() {
        changerStatut(StatutNotification.ENVOYEE);
    }

    void marquerEchec() {
        changerStatut(StatutNotification.ECHEC);
    }

    private void changerStatut(StatutNotification nouveauStatut) {
        this.statut = nouveauStatut;
        this.misAJourLe = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Compte getCompte() {
        return compte;
    }

    public CleApi getCleApi() {
        return cleApi;
    }

    public Canal getCanal() {
        return canal;
    }

    public String getDestinataire() {
        return destinataire;
    }

    public String getSujet() {
        return sujet;
    }

    public String getContenu() {
        return contenu;
    }

    public StatutNotification getStatut() {
        return statut;
    }

    public Instant getCreeLe() {
        return creeLe;
    }

    public Instant getMisAJourLe() {
        return misAJourLe;
    }

    public List<Tentative> getTentatives() {
        return Collections.unmodifiableList(tentatives);
    }
}
