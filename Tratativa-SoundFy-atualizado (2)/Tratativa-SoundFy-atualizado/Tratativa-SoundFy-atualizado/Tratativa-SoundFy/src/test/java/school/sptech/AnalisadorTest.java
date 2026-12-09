package school.sptech;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AnalisadorTest {
    private Artista artista(String nome) { Artista a = new Artista(); a.setNome(nome); return a; }
    private Genero genero(String nome) { Genero g = new Genero(); g.setNome(nome); return g; }
    @Test
    void selecionaMelhorRankingPorRegiao() {
        Analisador analisador = new Analisador();
        List<ConsumoArtista> dados = List.of(
            new ConsumoArtista("Sudeste", 3, 100, artista("Artista A")),
            new ConsumoArtista("Sudeste", 1, 300, artista("Artista B")),
            new ConsumoArtista("Nordeste", 2, 200, artista("Artista C"))
        );
        List<Tendencia> resultado = analisador.tendenciasArtistas(dados);
        assertEquals(2, resultado.size());
        assertEquals("Artista B", resultado.get(0).nome());
        assertEquals("Sudeste", resultado.get(0).regiao());
        assertEquals(1, resultado.get(0).ranking());
    }

    @Test
    void ignoraGenerosNaoIdentificados() {
        Analisador analisador = new Analisador();
        List<ConsumoGenero> dados = List.of(
            new ConsumoGenero("Sul", 1, 100, genero("Outros")),
            new ConsumoGenero("Sul", 2, 80, genero("Rock"))
        );
        List<Tendencia> resultado = analisador.tendenciasGeneros(dados);
        assertEquals(1, resultado.size());
        assertEquals("Rock", resultado.get(0).nome());
    }
}
