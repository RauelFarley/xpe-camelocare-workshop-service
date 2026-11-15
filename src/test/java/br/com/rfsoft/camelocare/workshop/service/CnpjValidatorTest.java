package br.com.rfsoft.camelocare.workshop.service;

import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CnpjValidatorTest {

    @Test
    void normalizesValidCnpjAndPreservesLeadingZero() {
        assertThat(CnpjValidator.normalize(" 04.252.011/0001-10 ")).isEqualTo("04252011000110");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "123", "04252011000111", "11111111111111", "A4252011000110"})
    void rejectsInvalidCnpj(String cnpj) {
        assertThatThrownBy(() -> CnpjValidator.normalize(cnpj))
                .isInstanceOf(BusinessValidationException.class);
    }
}
