package com.integracao.trabalho.donations.service;

/** Normalização e formatação de telefone brasileiro com DDD (10 ou 11 dígitos). */
public final class Telefone {

    private Telefone() {
    }

    public static String somenteDigitos(String telefone) {
        return telefone == null ? "" : telefone.replaceAll("\\D", "");
    }

    public static boolean valido(String telefone) {
        String d = somenteDigitos(telefone);
        return (d.length() == 10 || d.length() == 11) && d.charAt(0) != '0';
    }

    /** 85988887777 → (85) 98888-7777 · 8533334444 → (85) 3333-4444 */
    public static String formatar(String telefone) {
        String d = somenteDigitos(telefone);
        if (d.length() == 11) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 7) + "-" + d.substring(7);
        }
        if (d.length() == 10) {
            return "(" + d.substring(0, 2) + ") " + d.substring(2, 6) + "-" + d.substring(6);
        }
        return telefone;
    }
}
