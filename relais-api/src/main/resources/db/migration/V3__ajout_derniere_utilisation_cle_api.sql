-- Date du dernier appel authentifié avec cette clé, remplie par la vérification des clés (REL-13).
ALTER TABLE cle_api ADD COLUMN derniere_utilisation_le TIMESTAMPTZ;
