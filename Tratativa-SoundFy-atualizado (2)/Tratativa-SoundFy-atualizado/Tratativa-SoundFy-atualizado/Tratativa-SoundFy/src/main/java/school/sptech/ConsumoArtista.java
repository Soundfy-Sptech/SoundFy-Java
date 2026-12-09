package school.sptech;

public class ConsumoArtista extends Consumo {

    private Integer id;
    private Artista artista;

    public ConsumoArtista() {
    }

    public ConsumoArtista(String nomeRegiao, Integer ranking, Integer qtdStreams, Artista artista) {
        super(nomeRegiao, ranking, qtdStreams);
        this.artista = artista;
    }

    @Override
    public String getNome() {
        return artista.getNome();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Artista getArtista() {
        return artista;
    }

    public void setArtista(Artista artista) {
        this.artista = artista;
    }
}