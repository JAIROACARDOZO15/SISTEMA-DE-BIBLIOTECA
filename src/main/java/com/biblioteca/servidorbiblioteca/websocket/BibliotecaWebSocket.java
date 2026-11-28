
package com.biblioteca.servidorbiblioteca.websocket;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
public class BibliotecaWebSocket {

    private final SimpMessagingTemplate messagingTemplate;

    public BibliotecaWebSocket(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publicarCambio(String tipo, Object datos) {

        Map<String, Object> mensaje = new HashMap<>();

        mensaje.put("tipo", tipo);
        mensaje.put("datos", datos);
        mensaje.put("fecha", LocalDateTime.now().toString());

        // Enviar notificacion a todos los clientes conectados
        messagingTemplate.convertAndSend(
                "/topic/biblioteca",
                (Object) mensaje
        );
    }
}
