package com.integracao.trabalho.donations.mensageria;

/**
 * Routing keys por empresa na exchange topic: {@code empresa.{id}.{evento}}.
 * <p>
 * Cada empresa tem o seu "tópico" sem criar nada no RabbitMQ: a chave é montada na hora de publicar.
 * Usa o id numérico (claim "sub") e não o username, porque o "." do username ("igreja.sao.jose")
 * viraria palavras separadas na routing key.
 */
public final class RotasEmpresa {

    public static final String CAMPANHA = "campanha";
    public static final String AVISO = "aviso";

    private RotasEmpresa() {
    }

    public static String de(Long empresaId, String evento) {
        return "empresa." + (empresaId == null ? "desconhecida" : empresaId) + "." + evento;
    }
}
