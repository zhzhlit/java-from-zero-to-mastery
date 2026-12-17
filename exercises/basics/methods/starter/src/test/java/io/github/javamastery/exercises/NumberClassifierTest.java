package io.github.javamastery.exercises;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@Disabled("Implement NumberClassifier.classify first")
class NumberClassifierTest {

    @ParameterizedTest
    @CsvSource({"-3,negative", "0,zero", "8,positive"})
    void classifiesNumberBySign(int input, String expected) {
        assertEquals(expected, NumberClassifier.classify(input));
    }
}
