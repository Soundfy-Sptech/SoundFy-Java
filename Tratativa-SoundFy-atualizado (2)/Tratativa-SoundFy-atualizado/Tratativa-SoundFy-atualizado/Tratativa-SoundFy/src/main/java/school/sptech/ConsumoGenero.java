package school.sptech;

public class ConsumoGenero extends Consumo {

    private Integer idConsumoMusical;
    private Genero genero;

    public ConsumoGenero() {
    }

    public ConsumoGenero(String nomeRegiao, Integer ranking, Integer qtdStreams, Genero genero) {
        super(nomeRegiao, ranking, qtdStreams);
        this.genero = genero;
    }

    @Override
    public String getNome() {
        return genero.getNome();
    }

    public Integer getIdConsumoMusical() {
        return idConsumoMusical;
    }

    public void setIdConsumoMusical(Integer idConsumoMusical) {
        this.idConsumoMusical = idConsumoMusical;
    }

    public Genero getGenero() {
        return genero;
    }

    public void setGenero(Genero genero) {
        this.genero = genero;
    }
}