package com.example.lab2;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

/** Фиксированные данные-заглушки: одинаковые для всех прогонов. */
@Component
public class ShopData {

    public record Order(String id, String customerId, String product, String status,
                        String track, String date, boolean returnable, String returnNote) {}

    public record Limit(int left, int perYear) {}

    private final Map<String, Order> orders = new LinkedHashMap<>();
    private final Map<String, Limit> limits = new LinkedHashMap<>();
    private final Map<String, Integer> stock = new LinkedHashMap<>();

    public ShopData() {
        orders.put("7700-1234", new Order("7700-1234", "C-42", "Наушники AirSound", "IN_TRANSIT",
                "RR123456789RU", "2026-12-24", false, "заказ ещё не доставлен"));
        orders.put("7700-1235", new Order("7700-1235", "C-42", "Чехол для телефона", "DELIVERED",
                "RR987654321RU", "2026-12-10", true, "возврат возможен до 2026-12-24"));
        orders.put("7700-2001", new Order("7700-2001", "C-17", "Книга Java для начинающих", "DELIVERED",
                "RR111222333RU", "2026-11-16", false, "срок возврата истёк 2026-11-30"));
        orders.put("7700-3001", new Order("7700-3001", "C-17", "Кофемашина Brew", "PROCESSING",
                null, "2026-12-28", false, "заказ ещё не доставлен"));
        orders.put("7700-3002", new Order("7700-3002", "C-08", "Рюкзак CityPack", "IN_TRANSIT",
                "RR444555666RU", "2026-12-22", false, "заказ ещё не доставлен"));
        orders.put("7700-4001", new Order("7700-4001", "C-08", "Клавиатура KeyPro", "DELIVERED",
                "RR777888999RU", "2026-12-15", true, "возврат возможен до 2027-01-05"));
        orders.put("7700-5005", new Order("7700-5005", "C-23", "Монитор ViewMax 27", "CANCELLED",
                null, null, false, "заказ отменён"));
        orders.put("7700-6006", new Order("7700-6006", "C-23", "Лампа LumaDesk", "DELIVERED",
                "RR000111222RU", "2026-12-12", false, "товар этой категории возврату не подлежит"));

        limits.put("C-42", new Limit(3, 5));
        limits.put("C-17", new Limit(0, 5));
        limits.put("C-08", new Limit(5, 5));
        limits.put("C-23", new Limit(2, 5));

        stock.put("Наушники AirSound", 12);
        stock.put("Чехол для телефона", 0);
        stock.put("Книга Java для начинающих", 7);
        stock.put("Кофемашина Brew", 3);
        stock.put("Рюкзак CityPack", 25);
        stock.put("Клавиатура KeyPro", 0);
        stock.put("Монитор ViewMax 27", 4);
        stock.put("Лампа LumaDesk", 9);
    }

    public Optional<Order> order(String id) {
        return Optional.ofNullable(id == null ? null : orders.get(id.trim()));
    }

    public Optional<Limit> limit(String customerId) {
        return Optional.ofNullable(customerId == null ? null : limits.get(customerId.trim().toUpperCase()));
    }

    /** Нестрогий поиск товара по названию: модель может передать название не дословно. */
    public Optional<Map.Entry<String, Integer>> stock(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String q = name.trim().toLowerCase();
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            String key = e.getKey().toLowerCase();
            if (key.contains(q) || q.contains(key)) {
                return Optional.of(e);
            }
        }
        for (Map.Entry<String, Integer> e : stock.entrySet()) {
            String key = e.getKey().toLowerCase();
            for (String token : q.split("\\s+")) {
                if (token.length() >= 4 && key.contains(token)) {
                    return Optional.of(e);
                }
            }
        }
        return Optional.empty();
    }
}