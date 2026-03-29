package com.fitness.iaservice.service;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import com.fitness.iaservice.model.Activity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AcrtivityMessageListener {

    @RabbitListener(queues = "activity.queue")
    public void procesosActivityMessage(Activity activity) {
        log.info("Received activity for processing: {}", activity);
        // Aquí puedes agregar la lógica para procesar el mensaje recibido
    }
}
