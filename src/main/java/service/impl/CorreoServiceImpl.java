package com.inksticker.service.impl;

import com.inksticker.service.CorreoService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class CorreoServiceImpl implements CorreoService {

    private final JavaMailSender mailSender;

    @Value("${inksticker.url-base}")
    private String urlBase;

    public CorreoServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void enviarCorreoHtml(String para,
            String asunto,
            String contenido) throws MessagingException {

        MimeMessage mensaje = mailSender.createMimeMessage();
        MimeMessageHelper correo =
                new MimeMessageHelper(mensaje, true, "UTF-8");

        correo.setTo(para);
        correo.setSubject(asunto);
        correo.setText(contenido, true);

        mailSender.send(mensaje);
    }

    @Override
    public void enviarCorreoVerificacion(String para,
            String nombre,
            String token) throws MessagingException {

        String enlace = urlBase + "/verificar?token=" + token;

        String contenido = """
            <div style="background-color:#f0f0f0;
                        padding:30px;
                        font-family:Arial,sans-serif;">

                <div style="max-width:550px;
                            margin:auto;
                            background-color:#171717;
                            color:white;
                            border-radius:12px;
                            overflow:hidden;
                            text-align:center;">

                    <div style="padding:30px;
                                border-bottom:3px solid #D4AA42;">

                        <h1 style="margin:0;">
                            Ink<span style="color:#D4AA42;">Sticker</span>
                        </h1>

                        <p style="color:#D4AA42;font-size:12px;">
                            TU ESTILO. TU IDENTIDAD.
                        </p>

                    </div>

                    <div style="padding:35px;">

                        <h2>¡Bienvenido a InkSticker!</h2>

                        <p>Hola, %s.</p>

                        <p style="color:#bdbdbd;line-height:1.6;">
                            Gracias por formar parte de nuestra comunidad.
                            Estás a un paso de comenzar a explorar
                            y personalizar nuestros productos.
                        </p>

                        <p style="color:#bdbdbd;">
                            Confirma tu dirección de correo electrónico
                            para activar tu cuenta.
                        </p>

                        <a href="%s"
                           style="display:inline-block;
                                  background-color:#D4AA42;
                                  color:#171717;
                                  padding:15px 35px;
                                  text-decoration:none;
                                  font-weight:bold;
                                  border-radius:8px;
                                  margin:20px 0;">

                            Verificar mi cuenta

                        </a>

                        <p style="color:#999999;font-size:13px;">
                            Este enlace será válido durante 24 horas.
                        </p>

                        <hr style="border:0;
                                   border-top:1px solid #393939;">

                        <p style="color:#999999;font-size:12px;">
                            Si no solicitaste la creación de esta cuenta,
                            puedes ignorar este correo.
                        </p>

                    </div>

                    <div style="background-color:#101010;
                                padding:20px;">

                        <p style="color:#D4AA42;font-size:13px;">
                            Diseño · Creatividad · Personalidad
                        </p>

                        <p style="color:#999999;font-size:11px;">
                            © 2026 InkSticker.
                            Todos los derechos reservados.
                        </p>

                    </div>

                </div>

            </div>
            """.formatted(
                    HtmlUtils.htmlEscape(nombre),
                    HtmlUtils.htmlEscape(enlace)
            );

        enviarCorreoHtml(
                para,
                "InkSticker | Verifica tu cuenta",
                contenido
        );
    }
}