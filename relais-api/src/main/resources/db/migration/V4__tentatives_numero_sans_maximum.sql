-- Une relance (REL-34) continue la numérotation des tentatives (4, 5, 6...) : on garde seulement le minimum.
ALTER TABLE tentative DROP CONSTRAINT ck_tentative_numero;
ALTER TABLE tentative ADD CONSTRAINT ck_tentative_numero CHECK (numero >= 1);
