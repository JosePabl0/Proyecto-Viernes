package com.inksticker.service;

import jakarta.mail.MessagingException;

public interface CorreoService {

    void enviarCorreoHtml(String para,
            String asunto,
            String contenido) throws MessagingException;

    void enviarCorreoVerificacion(String para,
            String nombre,
            String token) throws MessagingException;
}