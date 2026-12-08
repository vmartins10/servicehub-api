package com.servicehub.model;

/** Papel único por usuário (Mapa §2). Só um ADMIN muda o papel de alguém. */
public enum Role {
    ADMIN,
    PROVIDER,
    CLIENT
}
