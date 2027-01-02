package fr.gherriy.relais.api.modele;

import java.util.List;

public class VariablesManquantesException extends RuntimeException {

    private final List<String> variables;

    public VariablesManquantesException(List<String> variables) {
        super("Variables manquantes pour ce modèle : " + String.join(", ", variables));
        this.variables = List.copyOf(variables);
    }

    public List<String> getVariables() {
        return variables;
    }
}
