package com.educa.msprestamos.messaging;

import com.educa.msprestamos.model.Prestamo;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;


@Component
public class AvisoPrestamoPublisher {

    private static final Logger log = LoggerFactory.getLogger(AvisoPrestamoPublisher.class);

    private final String queueUrl;
    private final SqsClient sqsClient;

    public AvisoPrestamoPublisher(@Value("${aws.sqs.queue-url:}") String queueUrl,
                                  @Value("${aws.region:us-east-1}") String region) {
        this.queueUrl = queueUrl;
        this.sqsClient = queueUrl.isBlank() ? null : SqsClient.builder().region(Region.of(region)).build();
    }

    public void publicar(Prestamo prestamo) {
        if (sqsClient == null) {
            log.info("SQS no configurado: no se publica el aviso del prestamo {}", prestamo.getId());
            return;
        }
        String cuerpo = String.format(
                "{\"prestamoId\":%d,\"usuarioId\":%d,\"libroId\":%d,\"fechaDevolucionEstimada\":\"%s\"}",
                prestamo.getId(), prestamo.getUsuarioId(), prestamo.getLibroId(),
                prestamo.getFechaDevolucionEstimada());
        try {
            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl).messageBody(cuerpo).build());
            log.info("Aviso del prestamo {} publicado en SQS", prestamo.getId());
        } catch (Exception e) {
            log.warn("No se pudo publicar el aviso del prestamo {}: {}", prestamo.getId(), e.getMessage());
        }
    }

    @PreDestroy
    void cerrar() {
        if (sqsClient != null) {
            sqsClient.close();
        }
    }
}