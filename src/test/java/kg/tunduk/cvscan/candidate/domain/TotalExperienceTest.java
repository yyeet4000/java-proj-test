package kg.tunduk.cvscan.candidate.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TotalExperienceTest {

    @ParameterizedTest
    @CsvSource({
            "'~3.5 г.', 42",
            "'4 года', 48",
            "'1 г. 6 мес.', 18",
            "'7 месяцев', 7",
            "'2,5 года', 30",
            "'3', 36"
    })
    void convertsDisplayValueToMonths(String value, int expectedMonths) {
        assertThat(TotalExperience.toMonths(value)).isEqualTo(expectedMonths);
    }

    @Test
    void returnsNullWhenValueHasNoDuration() {
        assertThat(TotalExperience.toMonths(null)).isNull();
        assertThat(TotalExperience.toMonths("не указано")).isNull();
        assertThat(TotalExperience.toMonths("999999999999999999999 лет")).isNull();
    }
}
