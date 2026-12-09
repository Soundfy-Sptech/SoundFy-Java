package school.sptech;

public record Tendencia(Tipo tipo, String nome, String regiao, Integer ranking, String mensagem) {

    public enum Tipo {
        ARTISTA,
        GENERO
    }
}
