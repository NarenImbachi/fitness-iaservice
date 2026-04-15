# Microservicio de IA para Fitness (iaservice)

## Descripción General

`iaservice` es un microservicio Spring Boot diseñado para generar recomendaciones personalizadas de fitness. Utiliza un modelo de IA generativa (Gemini) para analizar los datos de las actividades físicas de los usuarios y proporcionar información detallada, sugerencias de mejora, próximos entrenamientos y pautas de seguridad.

Este servicio opera de forma asíncrona, consumiendo eventos de actividad física desde una cola de RabbitMQ, y expone una API REST para consultar las recomendaciones generadas.

## Tabla de Contenidos

- [Microservicio de IA para Fitness (iaservice)](#microservicio-de-ia-para-fitness-iaservice)
  - [Descripción General](#descripción-general)
  - [Tabla de Contenidos](#tabla-de-contenidos)
  - [Primeros Pasos](#primeros-pasos)
    - [Prerrequisitos](#prerrequisitos)
  - [Estructura del Proyecto](#estructura-del-proyecto)
  - [Configuración](#configuración)
    - [Configuración Local (`application.yaml`)](#configuración-local-applicationyaml)
    - [Configuración Centralizada (`iaservice.yaml` en Config Server)](#configuración-centralizada-iaserviceyaml-en-config-server)
  - [Base de Datos](#base-de-datos)
  - [API Endpoints](#api-endpoints)
  - [Comunicación Asíncrona](#comunicación-asíncrona)
  - [Modelos de Dominio](#modelos-de-dominio)
  - [Servicios](#servicios)
  - [Cómo Ejecutar el Servicio](#cómo-ejecutar-el-servicio)

## Primeros Pasos

### Prerrequisitos

Para ejecutar este microservicio, necesitarás tener instalado lo siguiente:

- **Java 21** (o superior)
- **Maven 3.x**
- **Docker** (recomendado para levantar la infraestructura)
- Una clave de API para **Google Gemini**.

La infraestructura necesaria es:
- **MongoDB**: Base de datos NoSQL para almacenar las recomendaciones.
- **RabbitMQ**: Broker de mensajería para la comunicación asíncrona.
- **Eureka Server**: Para el registro y descubrimiento de servicios.
- **Config Server**: Para la gestión centralizada de la configuración.

## Estructura del Proyecto

```
iaservice/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/
    │   │   └── com/fitness/iaservice/
    │   │       ├── config/         # Clases de configuración de Spring
    │   │       ├── controller/     # Controladores REST
    │   │       ├── model/          # Entidades de la base de datos
    │   │       ├── repo/           # Repositorios de Spring Data
    │   │       ├── service/        # Lógica de negocio
    │   │       └── IaserviceApplication.java
    │   └── resources/
    │       └── application.yaml  # Configuración local del servicio
    └── test/
```

## Configuración

### Configuración Local (`application.yaml`)

La configuración principal del servicio se encuentra en el `configserver`. El archivo local `application.yaml` solo especifica el nombre de la aplicación y la ubicación del servidor de configuración.

```yaml
spring:
  application:
    name: iaservice
  config:
    import: optional:configserver:http://localhost:8888
```

### Configuración Centralizada (`iaservice.yaml` en Config Server)

Todas las propiedades importantes se gestionan en el `configserver`.

```yaml
spring:
  data:
    mongodb:
      uri: ${MONGODB_URI:mongodb://root:root@localhost:27017/?authSource=admin}
      database: fitnessrecommendation
  rabbitmq:
    host: ${RABBITMQ_HOST:localhost}
    port: ${RABBITMQ_PORT:5672}
    username: ${RABBITMQ_USER:guest}
    password: ${RABBITMQ_PASSWORD:guest}

rabbitmq:
  exchange: 
    name: fitness.exchange
  queue:
    name: activity.queue
  routing:
    key: activity.tracking

eureka:
  client:
    serviceUrl:
      defaultZone: ${EUREKA_SERVER_URL:http://localhost:8761/eureka/}
  instance:
    prefer-ip-address: true  

gemini:
  api:
    key: ${GEMINI_API_KEY}
    base-url: ${GEMINI_API_BASE_URL}
    generate-content-endpoint: ${GEMINI_GENERATE_CONTENT_ENDPOINT}

server:
  port: ${PORT:8083}
```

- **MongoDB**: Configura la URI de conexión y el nombre de la base de datos.
- **RabbitMQ**: Define los detalles de conexión al broker y los nombres del `exchange`, `queue` y `routing key`.
- **Eureka**: Especifica la URL del servidor Eureka para el registro del servicio.
- **Gemini API**: Almacena la clave de la API y las URLs base para interactuar con el modelo de IA.
- **Server Port**: Define el puerto en el que se ejecutará el servicio (por defecto `8083`).

## Base de Datos

El servicio utiliza **MongoDB** para persistir las recomendaciones generadas. La colección principal es `recommendations`, que almacena documentos con la estructura del modelo `Recommendation`.

## API Endpoints

El `RecommendationController` expone los siguientes endpoints:

- **`GET /api/recommendations/user/{userId}`**
  - **Descripción**: Recupera una lista de todas las recomendaciones generadas para un ID de usuario específico.
  - **Respuesta Exitosa (200 OK)**:
    ```json
    [
      {
        "id": "...",
        "activityId": "...",
        "userId": "...",
        "activityType": "Running",
        "recommendation": "...",
        "improvements": ["..."],
        "suggestions": ["..."],
        "safety": ["..."],
        "createdAt": "..."
      }
    ]
    ```

- **`GET /api/recommendations/activity/{activityId}`**
  - **Descripción**: Recupera la recomendación específica asociada a un ID de actividad.
  - **Respuesta Exitosa (200 OK)**:
    ```json
    {
      "id": "...",
      "activityId": "...",
      "userId": "...",
      // ... resto de los campos
    }
    ```

## Comunicación Asíncrona

`iaservice` utiliza **RabbitMQ** para procesar actividades de forma desacoplada.

- **Exchange**: `fitness.exchange`
- **Queue**: `activity.queue`
- **Routing Key**: `activity.tracking`

El `ActivityMessageListener` está suscrito a la cola `activity.queue`. Cuando un microservicio (como `activityservice`) publica un mensaje con un objeto `Activity`, este listener lo consume, invoca al `ActivityAIService` para generar la recomendación y la guarda en la base de datos.

## Modelos de Dominio

- **`Activity`**: Representa los datos de una actividad física recibida del message broker. No es una entidad persistente en este servicio.
- **`Recommendation`**: Representa la recomendación generada por la IA. Es la entidad principal que se almacena en MongoDB.

## Servicios

- **`ActivityAIService`**: Orquesta la generación de recomendaciones. Construye el `prompt` para la IA, llama al `GeminiAIService` y procesa la respuesta JSON para crear un objeto `Recommendation`.
- **`GeminiAIService`**: Cliente HTTP que se comunica directamente con la API de Google Gemini para obtener el análisis de la actividad.
- **`RecommendationService`**: Proporciona la lógica de negocio para las operaciones de consulta expuestas por el `RecommendationController`.
- **`ActivityMessageListener`**: Servicio que actúa como consumidor de RabbitMQ.

## Cómo Ejecutar el Servicio

1.  **Clona el repositorio.**
2.  **Asegúrate de que toda la infraestructura prerrequisito esté en ejecución** (MongoDB, RabbitMQ, Eureka, Config Server).
3.  **Configura las variables de entorno** necesarias en el `configserver` o directamente en tu entorno de ejecución, especialmente `GEMINI_API_KEY`.
4.  **Ejecuta el servicio** usando Maven:
    ```bash
    mvn spring-boot:run
    ```
    O empaquétalo en un JAR y ejecútalo:
    ```bash
    mvn clean package
    java -jar target/iaservice-0.0.1-SNAPSHOT.jar
    ```
