package org.example;

public class TicketCalculator {

    private static final double ZONE_1_PRICE = 50.0;
    private static final double ZONE_2_PRICE = 75.0;
    private static final double ZONE_3_PRICE = 100.0;
    private static final double CHILD_DISCOUNT = 0.5;

    private final CardService cardService;

    public enum TicketType {
        ADULT,
        CHILD
    }

    // Конструктор с внедрением зависимости
    public TicketCalculator(CardService cardService) {
        this.cardService = cardService;
    }

    // Существующий метод для расчета без карты
    public static double calculateFare(int zones, TicketType ticketType) {
        if (zones < 1 || zones > 3) {
            throw new IllegalArgumentException("Количество зон должно быть 1, 2 или 3. Получено: " + zones);
        }
        if (ticketType == null) {
            throw new IllegalArgumentException("Тип билета не может быть null");
        }

        double basePrice;
        switch (zones) {
            case 1:
                basePrice = ZONE_1_PRICE;
                break;
            case 2:
                basePrice = ZONE_2_PRICE;
                break;
            case 3:
                basePrice = ZONE_3_PRICE;
                break;
            default:
                throw new IllegalArgumentException("Недопустимое количество зон: " + zones);
        }

        if (ticketType == TicketType.CHILD) {
            return basePrice * (1 - CHILD_DISCOUNT);
        }

        return basePrice;
    }

    // Новый метод для расчета с картой
    public double calculateFareWithCard(int zones, TicketType ticketType, String cardId) {
        // Проверка входных параметров
        if (cardId == null || cardId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID карты не может быть пустым");
        }

        // Проверяем статус карты
        CardStatus status;
        try {
            status = cardService.checkStatus(cardId);
        } catch (Exception e) {
            throw new CardServiceException("Ошибка при проверке статуса карты: " + e.getMessage());
        }

        // Обрабатываем различные статусы
        switch (status) {
            case BLOCKED:
                throw new CardServiceException("Карта заблокирована");

            case INSUFFICIENT_FUNDS:
                throw new CardServiceException("Недостаточно средств на карте");

            case ACTIVE:
                // Проверяем баланс
                double balance;
                try {
                    balance = cardService.getBalance(cardId);
                } catch (Exception e) {
                    throw new CardServiceException("Ошибка при получении баланса: " + e.getMessage());
                }

                double fare = calculateFare(zones, ticketType);

                if (balance < fare) {
                    throw new CardServiceException("Недостаточно средств для поездки. Нужно: " +
                            fare + ", доступно: " + balance);
                }

                // Списываем средства
                try {
                    cardService.withdraw(cardId, fare);
                } catch (Exception e) {
                    throw new CardServiceException("Ошибка при списании средств: " + e.getMessage());
                }

                return fare;

            default:
                throw new CardServiceException("Неизвестный статус карты: " + status);
        }
    }
}