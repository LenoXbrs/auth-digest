package com.integracao.trabalho.donations.service;

import com.integracao.trabalho.donations.dto.InstituicaoProximaResponse;
import com.integracao.trabalho.donations.dto.InstituicaoRequest;
import com.integracao.trabalho.donations.dto.InstituicaoResponse;
import com.integracao.trabalho.donations.exception.ApiException;
import com.integracao.trabalho.donations.integration.GoogleGeocodingClient;
import com.integracao.trabalho.donations.model.Instituicao;
import com.integracao.trabalho.donations.repository.InstituicaoRepository;
import com.integracao.trabalho.donations.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class InstituicaoService {

    static final double RAIO_MAXIMO_KM = 50;
    private static final int LIMITE_PROXIMAS = 50;
    private static final double RAIO_TERRA_KM = 6371.0;

    private final InstituicaoRepository instituicaoRepository;
    private final GoogleGeocodingClient geocoding;

    public InstituicaoService(InstituicaoRepository instituicaoRepository, GoogleGeocodingClient geocoding) {
        this.instituicaoRepository = instituicaoRepository;
        this.geocoding = geocoding;
    }

    public InstituicaoResponse salvarMinha(InstituicaoRequest request, UsuarioAutenticado empresa) {
        String telefone = vazioComoNulo(request.telefone());
        if (telefone != null && !Telefone.valido(telefone)) {
            throw ApiException.invalido("Telefone deve ter DDD e 10 ou 11 dígitos");
        }
        Instituicao instituicao = instituicaoRepository.findByUsername(empresa.username())
                .orElseGet(() -> new Instituicao(empresa.username()));
        String enderecoAnterior = instituicao.getId() == null ? null : instituicao.enderecoParaGeocodificar();

        instituicao.atualizarDados(request.nome().trim(), digitosOuNulo(request.cnpj()),
                telefone == null ? null : Telefone.somenteDigitos(telefone),
                vazioComoNulo(request.horarioAtendimento()));
        instituicao.atualizarEndereco(Telefone.somenteDigitos(request.cep()), request.logradouro().trim(),
                request.numero().trim(), vazioComoNulo(request.complemento()), request.bairro().trim(),
                request.cidade().trim(), request.uf().toUpperCase(Locale.ROOT));

        boolean enderecoMudou = !instituicao.enderecoParaGeocodificar().equals(enderecoAnterior);
        if (enderecoMudou || !instituicao.temCoordenadas()) {
            Optional<GoogleGeocodingClient.Coordenadas> coordenadas =
                    geocoding.geocodificar(instituicao.enderecoParaGeocodificar());
            if (coordenadas.isPresent()) {
                instituicao.definirCoordenadas(coordenadas.get().latitude(), coordenadas.get().longitude());
            } else if (enderecoMudou) {
                instituicao.definirCoordenadas(null, null);
            }
        }
        return InstituicaoResponse.de(instituicaoRepository.saveAndFlush(instituicao));
    }

    @Transactional(readOnly = true)
    public InstituicaoResponse buscar(String username) {
        return instituicaoRepository.findByUsername(username)
                .map(InstituicaoResponse::de)
                .orElseThrow(() -> ApiException.naoEncontrado(
                        "Instituição " + username + " ainda não cadastrou seus dados"));
    }

    @Transactional(readOnly = true)
    public Optional<Instituicao> buscarEntidade(String username) {
        return instituicaoRepository.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public List<InstituicaoProximaResponse> proximas(double latitude, double longitude, double raioKm) {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw ApiException.invalido("Latitude deve estar entre -90 e 90 e longitude entre -180 e 180");
        }
        if (raioKm <= 0 || raioKm > RAIO_MAXIMO_KM) {
            throw ApiException.invalido("raioKm deve ser maior que 0 e no máximo " + (int) RAIO_MAXIMO_KM);
        }
        return instituicaoRepository.buscarProximas(latitude, longitude, raioKm, LIMITE_PROXIMAS).stream()
                .map(i -> InstituicaoProximaResponse.de(i,
                        distanciaKm(latitude, longitude, i.getLatitude(), i.getLongitude())))
                .toList();
    }

    static double distanciaKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        double km = 2 * RAIO_TERRA_KM * Math.asin(Math.min(1, Math.sqrt(a)));
        return Math.round(km * 100) / 100.0;
    }

    private static String digitosOuNulo(String valor) {
        String digitos = Telefone.somenteDigitos(valor);
        return digitos.isEmpty() ? null : digitos;
    }

    private static String vazioComoNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
