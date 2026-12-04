package com.integracao.trabalho.donations.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Locale;

@Entity
@Table(name = "instituicoes")
public class Instituicao {

    public static final int TAMANHO_LOCAL_ENTREGA = 255;
    private static final String GOOGLE_MAPS_ROTA = "https://www.google.com/maps/dir/?api=1&destination=";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true, length = 100, updatable = false)
    private String username;

    @Column(name = "nome", nullable = false, length = 150)
    private String nome;

    @Column(name = "cnpj", length = 14)
    private String cnpj;

    @Column(name = "telefone", length = 11)
    private String telefone;

    @Column(name = "cep", nullable = false, length = 8)
    private String cep;

    @Column(name = "logradouro", nullable = false, length = 150)
    private String logradouro;

    @Column(name = "numero", nullable = false, length = 10)
    private String numero;

    @Column(name = "complemento", length = 60)
    private String complemento;

    @Column(name = "bairro", nullable = false, length = 80)
    private String bairro;

    @Column(name = "cidade", nullable = false, length = 80)
    private String cidade;

    @Column(name = "uf", nullable = false, length = 2, columnDefinition = "CHAR(2)")
    private String uf;

    @Column(name = "horario_atendimento", length = 150)
    private String horarioAtendimento;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    protected Instituicao() {
    }

    public Instituicao(String username) {
        this.username = username;
    }

    @PrePersist
    void aoCriar() {
        criadoEm = LocalDateTime.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = LocalDateTime.now();
    }

    public void atualizarDados(String nome, String cnpj, String telefone, String horarioAtendimento) {
        this.nome = nome;
        this.cnpj = cnpj;
        this.telefone = telefone;
        this.horarioAtendimento = horarioAtendimento;
    }

    public void atualizarEndereco(String cep, String logradouro, String numero, String complemento, String bairro,
                                  String cidade, String uf) {
        this.cep = cep;
        this.logradouro = logradouro;
        this.numero = numero;
        this.complemento = complemento;
        this.bairro = bairro;
        this.cidade = cidade;
        this.uf = uf;
    }

    public void definirCoordenadas(Double latitude, Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public boolean temCoordenadas() {
        return latitude != null && longitude != null;
    }

    public String enderecoParaGeocodificar() {
        return enderecoCompleto() + ", " + cep + ", Brasil";
    }

    public String mapsUrl() {
        String destino = temCoordenadas()
                ? String.format(Locale.ROOT, "%.6f,%.6f", latitude, longitude)
                : URLEncoder.encode(enderecoParaGeocodificar(), StandardCharsets.UTF_8);
        return GOOGLE_MAPS_ROTA + destino;
    }

    public String enderecoCompleto() {
        StringBuilder texto = new StringBuilder(logradouro).append(", ").append(numero);
        if (complemento != null && !complemento.isBlank()) {
            texto.append(" - ").append(complemento);
        }
        texto.append(", ").append(bairro).append(", ").append(cidade).append("-").append(uf);
        return texto.toString();
    }

    public String localEntregaPadrao() {
        String local = nome + ", " + enderecoCompleto();
        return local.length() <= TAMANHO_LOCAL_ENTREGA ? local : local.substring(0, TAMANHO_LOCAL_ENTREGA);
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getNome() {
        return nome;
    }

    public String getCnpj() {
        return cnpj;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getCep() {
        return cep;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getNumero() {
        return numero;
    }

    public String getComplemento() {
        return complemento;
    }

    public String getBairro() {
        return bairro;
    }

    public String getCidade() {
        return cidade;
    }

    public String getUf() {
        return uf;
    }

    public String getHorarioAtendimento() {
        return horarioAtendimento;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getAtualizadoEm() {
        return atualizadoEm;
    }
}
