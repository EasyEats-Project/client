package com.easyeats.client.validation;

import java.util.Locale;

/**
 * Normalização e validação de CNPJ numérico e alfanumérico (Receita Federal, IN RFB 2.229/2024).
 * Dígito verificador: módulo 11, valor de cada caractere = código ASCII - 48, pesos 2..9 da direita para a esquerda.
 */
public final class CnpjUtils {

    private CnpjUtils() {
    }

    /** Remove máscara (. - / e espaços) e converte para maiúsculas. */
    public static String normalize(String cnpj) {
        if (cnpj == null) {
            return null;
        }
        return cnpj.replaceAll("[.\\-/\\s]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean isValid(String cnpj) {
        String value = normalize(cnpj);
        if (value == null || !value.matches("[A-Z0-9]{12}[0-9]{2}")) {
            return false;
        }
        if (value.chars().distinct().count() == 1) {
            return false;
        }
        String base = value.substring(0, 12);
        int first = checkDigit(base);
        int second = checkDigit(base + first);
        return value.charAt(12) - '0' == first && value.charAt(13) - '0' == second;
    }

    private static int checkDigit(String base) {
        int sum = 0;
        int weight = 2;
        for (int i = base.length() - 1; i >= 0; i--) {
            sum += (base.charAt(i) - '0') * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}
