package org.example;

public class TicketCalculator {

    // Базовые тарифы для каждой зоны (можно менять при необходимости)
    private static final double ZONE_1_PRICE = 50.0;
    private static final double ZONE_2_PRICE = 75.0;
    private static final double ZONE_3_PRICE = 100.0;
    private static final double CHILD_DISCOUNT = 0.5; // 50%

    public enum TicketType {
        ADULT,
        CHILD
    }

    /**
     * Рассчитывает стоимость поездки.
     *
     * @param zones количество пересекаемых зон (1, 2, 3)
     * @param ticketType тип билета (ADULT или CHILD)
     * @return стоимость поездки
     * @throws IllegalArgumentException если зоны не 1,2,3 или ticketType null
     */
    public static double calculateFare(int zones, TicketType ticketType) {
        // Проверка входных данных
        if (zones < 1 || zones > 3) {
            throw new IllegalArgumentException("Количество зон должно быть 1, 2 или 3. Получено: " + zones);
        }
        if (ticketType == null) {
            throw new IllegalArgumentException("Тип билета не может быть null");
        }

        // Определяем базовую стоимость в зависимости от зон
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
                // Сюда никогда не попадем из-за проверки выше, но для безопасности
                throw new IllegalArgumentException("Недопустимое количество зон: " + zones);
        }

        // Применяем скидку для детского билета
        if (ticketType == TicketType.CHILD) {
            return basePrice * (1 - CHILD_DISCOUNT);
        }

        return basePrice;
    }
}