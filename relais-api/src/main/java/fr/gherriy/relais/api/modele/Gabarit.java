package fr.gherriy.relais.api.modele;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Petit moteur de modèles : remplace chaque {{nom}} par la valeur de la variable « nom ».
 * Volontairement limité (pas de conditions ni de boucles) : c'est tout ce dont Relais a besoin.
 */
public final class Gabarit {

    /** {{prenom}}, avec des espaces tolérés à l'intérieur : {{ prenom }}. */
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([A-Za-z_][A-Za-z0-9_]*)\\s*}}");

    private Gabarit() {
    }

    /** Noms des variables du texte, dans l'ordre de première apparition et sans doublon. */
    public static Set<String> variables(String texte) {
        Set<String> noms = new LinkedHashSet<>();
        Matcher matcher = VARIABLE.matcher(texte);
        while (matcher.find()) {
            noms.add(matcher.group(1));
        }
        return noms;
    }

    /** Remplace les variables. Toutes doivent avoir une valeur : l'appelant le vérifie avant. */
    public static String rendre(String texte, Map<String, String> valeurs) {
        // quoteReplacement : une valeur contenant $ ou \ est recopiée telle quelle.
        return VARIABLE.matcher(texte).replaceAll(variable -> Matcher.quoteReplacement(valeurs.get(variable.group(1))));
    }
}
