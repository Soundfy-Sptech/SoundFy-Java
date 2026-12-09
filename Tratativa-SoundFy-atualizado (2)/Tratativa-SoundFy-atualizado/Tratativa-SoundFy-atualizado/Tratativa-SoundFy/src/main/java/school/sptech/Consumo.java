package school.sptech;

public abstract class Consumo {

    private Integer qtdStreams;
    private Integer ranking;
    private Integer idRegiao;
    private String nomeRegiao;
    private Integer aparicoes;
    private Integer qtdMusicas;
    private Integer qtdCidades;

    public Consumo() {
    }

    public Consumo(String nomeRegiao, Integer ranking, Integer qtdStreams) {
        this.nomeRegiao = nomeRegiao;
        this.ranking = ranking;
        this.qtdStreams = qtdStreams;
    }

    public abstract String getNome();

    public Integer getAparicoes() {
        return aparicoes;
    }

    public void setAparicoes(Integer aparicoes) {
        this.aparicoes = aparicoes;
    }

    public Integer getQtdMusicas() {
        return qtdMusicas;
    }

    public void setQtdMusicas(Integer qtdMusicas) {
        this.qtdMusicas = qtdMusicas;
    }

    public Integer getQtdCidades() {
        return qtdCidades;
    }

    public void setQtdCidades(Integer qtdCidades) {
        this.qtdCidades = qtdCidades;
    }

    public Integer getQtdStreams() {
        return qtdStreams;
    }

    public void setQtdStreams(Integer qtdStreams) {
        this.qtdStreams = qtdStreams;
    }

    public Integer getRanking() {
        return ranking;
    }

    public void setRanking(Integer ranking) {
        this.ranking = ranking;
    }

    public Integer getIdRegiao() {
        return idRegiao;
    }

    public void setIdRegiao(Integer idRegiao) {
        this.idRegiao = idRegiao;
    }

    public String getNomeRegiao() {
        return nomeRegiao;
    }

    public void setNomeRegiao(String nomeRegiao) {
        this.nomeRegiao = nomeRegiao;
    }
}