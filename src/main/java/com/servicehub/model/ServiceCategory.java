package com.servicehub.model;

/**
 * Categorias de serviço (Mapa §3 / servicehub_schema.sql).
 * Os 21 valores são os mesmos do CHECK do banco; mapear com
 * {@code @Enumerated(EnumType.STRING)}, nunca ORDINAL.
 */
public enum ServiceCategory {
    LIMPEZA,
    DIARISTA,
    ENCANAMENTO,
    ELETRICA,
    JARDINAGEM,
    PINTURA,
    MARCENARIA,
    PEDREIRO,
    DEDETIZACAO,
    AR_CONDICIONADO,
    CHAVEIRO,
    MONTAGEM_MOVEIS,
    MUDANCA,
    SUPORTE_TECNICO,
    MANUTENCAO_COMPUTADORES,
    DESENVOLVIMENTO_SOFTWARE,
    REDES_E_INFRAESTRUTURA,
    SEGURANCA_DIGITAL,
    RECUPERACAO_DE_DADOS,
    CONSULTORIA_TI,
    OUTROS
}
