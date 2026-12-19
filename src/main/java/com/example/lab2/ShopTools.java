package com.example.lab2;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class ShopTools {

    private final ShopData data;
    private final ToolCallLog log;

    public ShopTools(ShopData data, ToolCallLog log) {
        this.data = data;
        this.log = log;
    }

    private static String q(String s) {
        return s == null ? "null" : "\"" + s.replace("\"", "'") + "\"";
    }

    // запрос факта
    @Tool(name = "get_order_status",
            description = "Возвращает текущий статус заказа и трек-номер по номеру заказа. "
                    + "Вызывай, когда пользователь спрашивает, где его заказ, в каком он статусе "
                    + "или какой у него трек-номер. Не используй для вопросов о сроках доставки и о возврате.")
    public String getOrderStatus(
            @ToolParam(description = "Номер заказа, например 7700-1234") String orderId) {
        var o = data.order(orderId);
        log.add("get_order_status", orderId, o.isPresent());
        if (o.isEmpty()) {
            return "{\"error\":\"order not found\",\"orderId\":" + q(orderId) + "}";
        }
        return "{\"orderId\":" + q(o.get().id()) + ",\"status\":" + q(o.get().status())
                + ",\"track\":" + q(o.get().track()) + "}";
    }

    // расчёт / лимит
    @Tool(name = "get_return_limit",
            description = "Возвращает, сколько возвратов за год ещё доступно клиенту и сколько разрешено всего. "
                    + "Вызывай, когда пользователь спрашивает про лимит или количество возвратов клиента. "
                    + "Не используй для вопроса, можно ли вернуть конкретный заказ.")
    public String getReturnLimit(
            @ToolParam(description = "Идентификатор клиента, например C-42") String customerId) {
        var l = data.limit(customerId);
        log.add("get_return_limit", customerId, l.isPresent());
        if (l.isEmpty()) {
            return "{\"error\":\"customer not found\",\"customerId\":" + q(customerId) + "}";
        }
        return "{\"customerId\":" + q(customerId.trim().toUpperCase()) + ",\"returnsLeft\":" + l.get().left()
                + ",\"returnsPerYear\":" + l.get().perYear() + "}";
    }

    // срок
    @Tool(name = "get_delivery_eta",
            description = "Возвращает дату доставки заказа: ожидаемую, если заказ ещё не доставлен, "
                    + "или фактическую, если уже доставлен. Вызывай, когда спрашивают «когда приедет», "
                    + "«к какому числу», «срок доставки», «успеет ли к дате». "
                    + "Не используй для вопросов о статусе и трек-номере.")
    public String getDeliveryEta(
            @ToolParam(description = "Номер заказа, например 7700-1234") String orderId) {
        var o = data.order(orderId);
        log.add("get_delivery_eta", orderId, o.isPresent());
        if (o.isEmpty()) {
            return "{\"error\":\"order not found\",\"orderId\":" + q(orderId) + "}";
        }
        boolean delivered = o.get().status().equals("DELIVERED");
        return "{\"orderId\":" + q(o.get().id()) + ",\"status\":" + q(o.get().status())
                + ",\"date\":" + q(o.get().date()) + ",\"delivered\":" + delivered + "}";
    }

    // поиск по параметру
    @Tool(name = "check_stock",
            description = "Возвращает, сколько единиц товара есть на складе, по названию товара. "
                    + "Вызывай, когда спрашивают про наличие товара, сколько штук осталось "
                    + "или можно ли купить товар сейчас.")
    public String checkStock(
            @ToolParam(description = "Название товара, например Наушники AirSound") String productName) {
        var s = data.stock(productName);
        log.add("check_stock", productName, s.isPresent());
        if (s.isEmpty()) {
            return "{\"error\":\"product not found\",\"query\":" + q(productName) + "}";
        }
        return "{\"product\":" + q(s.get().getKey()) + ",\"inStock\":" + s.get().getValue() + "}";
    }

    // проверка условия
    @Tool(name = "can_return",
            description = "Проверяет, можно ли вернуть конкретный заказ, и объясняет причину. "
                    + "Вызывай, когда пользователь хочет вернуть заказ или спрашивает, "
                    + "принимается ли возврат по номеру заказа. "
                    + "Не используй для вопроса о количестве оставшихся возвратов клиента.")
    public String canReturn(
            @ToolParam(description = "Номер заказа, например 7700-1235") String orderId) {
        var o = data.order(orderId);
        log.add("can_return", orderId, o.isPresent());
        if (o.isEmpty()) {
            return "{\"error\":\"order not found\",\"orderId\":" + q(orderId) + "}";
        }
        return "{\"orderId\":" + q(o.get().id()) + ",\"returnable\":" + o.get().returnable()
                + ",\"note\":" + q(o.get().returnNote()) + "}";
    }
}