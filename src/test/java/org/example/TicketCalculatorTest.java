package org.example;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketCalculatorTest {

    @Test
    void testZone1Adult() {
        double result = TicketCalculator.calculateFare(1, TicketCalculator.TicketType.ADULT);
        assertEquals(50.0, result, "Зона 1, взрослый билет должен стоить 50");
    }

    @Test
    void testZone1Child() {
        double result = TicketCalculator.calculateFare(1, TicketCalculator.TicketType.CHILD);
        assertEquals(25.0, result, "Зона 1, детский билет должен стоить 25 (50% скидка)");
    }

    @Test
    void testZone2Adult() {
        double result = TicketCalculator.calculateFare(2, TicketCalculator.TicketType.ADULT);
        assertEquals(75.0, result, "Зона 2, взрослый билет должен стоить 75");
    }

    @Test
    void testZone2Child() {
        double result = TicketCalculator.calculateFare(2, TicketCalculator.TicketType.CHILD);
        assertEquals(37.5, result, "Зона 2, детский билет должен стоить 37.5 (50% скидка)");
    }

    @Test
    void testZone3Adult() {
        double result = TicketCalculator.calculateFare(3, TicketCalculator.TicketType.ADULT);
        assertEquals(100.0, result, "Зона 3, взрослый билет должен стоить 100");
    }

    @Test
    void testZone3Child() {
        double result = TicketCalculator.calculateFare(3, TicketCalculator.TicketType.CHILD);
        assertEquals(50.0, result, "Зона 3, детский билет должен стоить 50 (50% скидка)");
    }

    // Негативные тесты
    @Test
    void testInvalidZoneZero() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            TicketCalculator.calculateFare(0, TicketCalculator.TicketType.ADULT);
        });
        assertTrue(exception.getMessage().contains("Количество зон должно быть 1, 2 или 3"));
    }

    @Test
    void testInvalidZoneNegative() {
        assertThrows(IllegalArgumentException.class, () -> {
            TicketCalculator.calculateFare(-1, TicketCalculator.TicketType.ADULT);
        });
    }

    @Test
    void testInvalidZoneLarge() {
        assertThrows(IllegalArgumentException.class, () -> {
            TicketCalculator.calculateFare(4, TicketCalculator.TicketType.ADULT);
        });
    }

    @Test
    void testNullTicketType() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            TicketCalculator.calculateFare(1, null);
        });
        assertTrue(exception.getMessage().contains("Тип билета не может быть null"));
    }
}