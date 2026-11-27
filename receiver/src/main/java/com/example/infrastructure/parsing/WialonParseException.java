package com.example.infrastructure.parsing;

public class WialonParseException extends RuntimeException {

    public enum Kind {
        STRUCTURE,      // нарушена структура пакета
        BAD_TIME,       // некорректное время
        BAD_COORDS,     // координаты вне диапазона
        BAD_MOTION,     // скорость / курс / высота
        BAD_SATELLITES, // количество спутников / HDOP
        BAD_IO,         // inputs/outputs
        BAD_ADC,        // ADC
        BAD_PARAMS      // дополнительные параметры
    }

    private final Kind kind;

    public WialonParseException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
