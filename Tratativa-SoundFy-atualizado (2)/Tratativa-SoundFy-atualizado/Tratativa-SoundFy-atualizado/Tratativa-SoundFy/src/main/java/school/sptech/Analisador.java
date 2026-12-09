package school.sptech;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Analisador {

    private static final List<String> GENEROS_IGNORADOS = List.of("Outros", "Não identificado");

    public List<String> artistasEmAltaPorRegiao(List<ConsumoArtista> consumos) {
        return mensagens(tendenciasArtistas(consumos));
    }

    public List<String> generosEmAltaPorRegiao(List<ConsumoGenero> consumos) {
        return mensagens(tendenciasGeneros(consumos));
    }

    public List<Tendencia> tendenciasArtistas(List<ConsumoArtista> consumos) {
        Map<String, Consumo> lideres = lideresPorRegiao(consumos, List.of());

        List<Tendencia> tendencias = new ArrayList<>();
        for (Consumo lider : lideres.values()) {
            tendencias.add(new Tendencia(Tendencia.Tipo.ARTISTA, lider.getNome(), lider.getNomeRegiao(),
                    lider.getRanking(), lider.getNome() + " em alta no " + lider.getNomeRegiao()));
        }
        return tendencias;
    }

    public List<Tendencia> tendenciasGeneros(List<ConsumoGenero> consumos) {
        Map<String, Consumo> lideres = lideresPorRegiao(consumos, GENEROS_IGNORADOS);

        List<Tendencia> tendencias = new ArrayList<>();
        for (Consumo lider : lideres.values()) {
            tendencias.add(new Tendencia(Tendencia.Tipo.GENERO, lider.getNome(), lider.getNomeRegiao(),
                    lider.getRanking(), lider.getNome() + " em alta na região " + lider.getNomeRegiao()));
        }
        return tendencias;
    }

    private List<String> mensagens(List<Tendencia> tendencias) {
        List<String> mensagens = new ArrayList<>();
        for (Tendencia tendencia : tendencias) {
            mensagens.add(tendencia.mensagem());
        }
        return mensagens;
    }

    private Map<String, Consumo> lideresPorRegiao(List<? extends Consumo> consumos, List<String> ignorados) {
        Map<String, Consumo> lideres = new LinkedHashMap<>();

        for (Consumo consumo : consumos) {
            if (ignorados.contains(consumo.getNome())) {
                continue;
            }

            Consumo atual = lideres.get(consumo.getNomeRegiao());
            if (atual == null || consumo.getRanking() < atual.getRanking()) {
                lideres.put(consumo.getNomeRegiao(), consumo);
            }
        }

        return lideres;
    }
}