package fr.gherriy.relais.api.modele;

import java.time.Instant;
import java.util.UUID;

import fr.gherriy.relais.api.compte.Compte;
import fr.gherriy.relais.api.notification.Canal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "modele")
public class Modele {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "compte_id", nullable = false)
    private Compte compte;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 64)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Canal canal;

    @Column(nullable = false, length = 255)
    private String objet;

    @Column(nullable = false)
    private String message;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected Modele() {
    }

    public Modele(Compte compte, String nom, String code, Canal canal, String objet, String message) {
        this.id = UUID.randomUUID();
        this.compte = compte;
        this.creeLe = Instant.now();
        modifier(nom, code, canal, objet, message);
    }

    public void modifier(String nom, String code, Canal canal, String objet, String message) {
        this.nom = nom;
        this.code = code;
        this.canal = canal;
        this.objet = objet;
        this.message = message;
        this.modifieLe = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Compte getCompte() {
        return compte;
    }

    public String getNom() {
        return nom;
    }

    public String getCode() {
        return code;
    }

    public Canal getCanal() {
        return canal;
    }

    public String getObjet() {
        return objet;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreeLe() {
        return creeLe;
    }

    public Instant getModifieLe() {
        return modifieLe;
    }
}
