package com.example.lab2;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatConfig {

    @Bean
    ChatClient chatClient(ChatClient.Builder builder, ShopTools shopTools) {
        return builder
                .defaultSystem("""
                Ты помощник поддержки интернет-магазина.
                Данные о заказах, возвратах, сроках доставки и наличии товаров бери только из инструментов.
                Если данных не хватает — вызови подходящий инструмент, не гадай и не выдумывай.
                Вопросы вне магазина и просто разговор — отвечай коротко сам, без инструментов.
                Отвечай по-русски, кратко, называй конкретные значения из инструмента.
                """)
                .defaultTools(shopTools)
                .build();
    }
}