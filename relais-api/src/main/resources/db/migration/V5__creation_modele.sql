-- Modèles de messages avec variables {{prenom}}, propres à chaque compte.
-- Le code (ex. reset-mot-de-passe) est ce que l'application envoie dans POST /v1/notifications.

CREATE TABLE modele (
    id         UUID         PRIMARY KEY,
    compte_id  UUID         NOT NULL,
    nom        VARCHAR(100) NOT NULL,
    code       VARCHAR(64)  NOT NULL,
    canal      VARCHAR(10)  NOT NULL,
    objet      VARCHAR(255) NOT NULL,
    message    TEXT         NOT NULL,
    cree_le    TIMESTAMPTZ  NOT NULL,
    modifie_le TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_modele_compte FOREIGN KEY (compte_id) REFERENCES compte (id),
    -- Sert aussi d'index pour chercher un modèle par compte et par code.
    CONSTRAINT uk_modele_compte_code UNIQUE (compte_id, code),
    CONSTRAINT ck_modele_canal CHECK (canal IN ('EMAIL')),
    CONSTRAINT ck_modele_code CHECK (code ~ '^[a-z0-9]+(-[a-z0-9]+)*$')
);
