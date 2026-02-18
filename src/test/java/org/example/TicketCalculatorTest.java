package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketCalculatorTest {

    @Mock
    private CardService cardService;

    private TicketCalculator calculator;

    private final String TEST_CARD_ID = "CARD-12345";

    @BeforeEach
    void setUp() {
        calculator = new TicketCalculator(cardService);
    }

    @Test
    @DisplayName("Должен корректно рассчитывать стоимость для взрослого билета в 1 зону")
    void shouldCalculateAdultFareForZone1() {
        double fare = TicketCalculator.calculateFare(1, TicketCalculator.TicketType.ADULT);
        assertEquals(50.0, fare);
    }

    @Test
    @DisplayName("Должен корректно рассчитывать стоимость для детского билета в 2 зоны")
    void shouldCalculateChildFareForZone2() {
        double fare = TicketCalculator.calculateFare(2, TicketCalculator.TicketType.CHILD);
        assertEquals(37.5, fare); // 75 * 0.5
    }

    @ParameterizedTest
    @MethodSource("provideInvalidZones")
    @DisplayName("Должен выбрасывать исключение при неверном количестве зон")
    void shouldThrowExceptionForInvalidZones(int invalidZone) {
        assertThrows(IllegalArgumentException.class,
                () -> TicketCalculator.calculateFare(invalidZone, TicketCalculator.TicketType.ADULT));
    }

    private static Stream<Integer> provideInvalidZones() {
        return Stream.of(0, 4, 5, -1, 100);
    }

    @Test
    @DisplayName("Должен выбрасывать исключение при null типе билета")
    void shouldThrowExceptionForNullTicketType() {
        assertThrows(IllegalArgumentException.class,
                () -> TicketCalculator.calculateFare(1, null));
    }

    @Test
    @DisplayName("Должен выбрасывать исключение при заблокированной карте")
    void shouldThrowExceptionWhenCardBlocked() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.BLOCKED);

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(2, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertEquals("Карта заблокирована", exception.getMessage());

        // Verify
        verify(cardService, times(1)).checkStatus(TEST_CARD_ID);
        verify(cardService, never()).getBalance(anyString());
        verify(cardService, never()).withdraw(anyString(), anyDouble());
    }

    @Test
    @DisplayName("Должен выбрасывать исключение при статусе InsufficientFunds")
    void shouldThrowExceptionWhenCardHasInsufficientFundsStatus() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.INSUFFICIENT_FUNDS);

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(2, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertEquals("Недостаточно средств на карте", exception.getMessage());

        // Verify
        verify(cardService, times(1)).checkStatus(TEST_CARD_ID);
        verify(cardService, never()).getBalance(anyString());
        verify(cardService, never()).withdraw(anyString(), anyDouble());
    }

    @Test
    @DisplayName("Должен выбрасывать исключение при недостаточном балансе для поездки")
    void shouldThrowExceptionWhenBalanceTooLow() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(50.0); // Баланс меньше стоимости поездки (75.0)

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(2, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertTrue(exception.getMessage().contains("Недостаточно средств для поездки"));

        // Verify
        verify(cardService, times(1)).checkStatus(TEST_CARD_ID);
        verify(cardService, times(1)).getBalance(TEST_CARD_ID);
        verify(cardService, never()).withdraw(anyString(), anyDouble());
    }

    @Test
    @DisplayName("Должен успешно списывать средства при активной карте и достаточном балансе")
    void shouldSuccessfullyWithdrawWhenCardActiveAndBalanceSufficient() {
        // Arrange
        double expectedFare = 75.0;

        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(200.0);
        doNothing().when(cardService).withdraw(TEST_CARD_ID, expectedFare);

        // Act
        double actualFare = calculator.calculateFareWithCard(
                2, TicketCalculator.TicketType.ADULT, TEST_CARD_ID);

        // Assert
        assertEquals(expectedFare, actualFare);

        // Verify
        verify(cardService, times(1)).checkStatus(TEST_CARD_ID);
        verify(cardService, times(1)).getBalance(TEST_CARD_ID);
        verify(cardService, times(1)).withdraw(TEST_CARD_ID, expectedFare);
    }

    @Test
    @DisplayName("Должен успешно списывать средства при точном балансе (граничное значение)")
    void shouldSuccessfullyWithdrawWhenBalanceExactlyEqualsFare() {
        // Arrange
        double expectedFare = 50.0;

        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(50.0); // Точно равна стоимости
        doNothing().when(cardService).withdraw(TEST_CARD_ID, expectedFare);

        // Act
        double actualFare = calculator.calculateFareWithCard(
                1, TicketCalculator.TicketType.ADULT, TEST_CARD_ID);

        // Assert
        assertEquals(expectedFare, actualFare);

        // Verify
        verify(cardService, times(1)).withdraw(TEST_CARD_ID, expectedFare);
    }

    @Test
    @DisplayName("Должен корректно обрабатывать детский билет с картой")
    void shouldHandleChildTicketWithCard() {
        // Arrange
        double expectedFare = 37.5; // 75 * 0.5

        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(100.0);
        doNothing().when(cardService).withdraw(TEST_CARD_ID, expectedFare);

        // Act
        double actualFare = calculator.calculateFareWithCard(
                2, TicketCalculator.TicketType.CHILD, TEST_CARD_ID);

        // Assert
        assertEquals(expectedFare, actualFare);
        verify(cardService).withdraw(TEST_CARD_ID, expectedFare);
    }

    @ParameterizedTest
    @MethodSource("provideTestDataForDifferentZones")
    @DisplayName("Должен корректно рассчитывать стоимость для разных зон с картой")
    void shouldCalculateCorrectFareForDifferentZones(int zones, TicketCalculator.TicketType type, double expectedFare) {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(200.0);

        // Act
        double actualFare = calculator.calculateFareWithCard(zones, type, TEST_CARD_ID);

        // Assert
        assertEquals(expectedFare, actualFare);
    }

    private static Stream<Arguments> provideTestDataForDifferentZones() {
        return Stream.of(
                Arguments.of(1, TicketCalculator.TicketType.ADULT, 50.0),
                Arguments.of(1, TicketCalculator.TicketType.CHILD, 25.0),
                Arguments.of(2, TicketCalculator.TicketType.ADULT, 75.0),
                Arguments.of(2, TicketCalculator.TicketType.CHILD, 37.5),
                Arguments.of(3, TicketCalculator.TicketType.ADULT, 100.0),
                Arguments.of(3, TicketCalculator.TicketType.CHILD, 50.0)
        );
    }

    @Test
    @DisplayName("Должен выбрасывать исключение при пустом ID карты")
    void shouldThrowExceptionForEmptyCardId() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateFareWithCard(1, TicketCalculator.TicketType.ADULT, ""));

        assertThrows(IllegalArgumentException.class,
                () -> calculator.calculateFareWithCard(1, TicketCalculator.TicketType.ADULT, null));
    }

    @Test
    @DisplayName("Должен обрабатывать исключения от CardService при проверке статуса")
    void shouldHandleCardServiceExceptionOnStatusCheck() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenThrow(new RuntimeException("Connection error"));

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(1, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertTrue(exception.getMessage().contains("Ошибка при проверке статуса карты"));
    }

    @Test
    @DisplayName("Должен обрабатывать исключения от CardService при получении баланса")
    void shouldHandleCardServiceExceptionOnGetBalance() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenThrow(new RuntimeException("Database error"));

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(1, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertTrue(exception.getMessage().contains("Ошибка при получении баланса"));
    }

    @Test
    @DisplayName("Должен обрабатывать исключения от CardService при списании средств")
    void shouldHandleCardServiceExceptionOnWithdraw() {
        // Arrange
        when(cardService.checkStatus(TEST_CARD_ID)).thenReturn(CardStatus.ACTIVE);
        when(cardService.getBalance(TEST_CARD_ID)).thenReturn(200.0);
        doThrow(new RuntimeException("Payment gateway error"))
                .when(cardService).withdraw(anyString(), anyDouble());

        // Act & Assert
        CardServiceException exception = assertThrows(CardServiceException.class,
                () -> calculator.calculateFareWithCard(1, TicketCalculator.TicketType.ADULT, TEST_CARD_ID));

        assertTrue(exception.getMessage().contains("Ошибка при списании средств"));
    }
}