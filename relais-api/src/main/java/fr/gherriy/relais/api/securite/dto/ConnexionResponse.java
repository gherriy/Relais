package fr.gherriy.relais.api.securite.dto;

public record ConnexionResponse(String jeton, String type, long expireDans) {

    @Override
    public String toString() {
        return "ConnexionResponse[type=" + type + ", expireDans=" + expireDans + "]";
    }
}
