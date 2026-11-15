package br.com.rfsoft.camelocare.workshop.service;

import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;

final class CnpjValidator {

    private CnpjValidator() {
    }

    static String normalize(String input) {
        if (input == null || input.isBlank()) {
            throw new BusinessValidationException("CNPJ é obrigatório.");
        }
        String digits = input.strip().replace(".", "").replace("/", "").replace("-", "");
        if (!digits.matches("[0-9]{14}") || digits.chars().distinct().count() == 1
                || checkDigit(digits, 12) != digits.charAt(12) - '0'
                || checkDigit(digits, 13) != digits.charAt(13) - '0') {
            throw new BusinessValidationException("CNPJ inválido.");
        }
        return digits;
    }

    private static int checkDigit(String digits, int length) {
        int sum = 0;
        int weight = 2;
        for (int index = length - 1; index >= 0; index--) {
            sum += (digits.charAt(index) - '0') * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }
}
