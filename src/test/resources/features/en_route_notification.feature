#language: es
Característica: Mensaje automático al cliente al salir el técnico

  Escenario: El cliente recibe el mensaje al marcar "voy en camino"
    Dado un trabajo agendado con teléfono de cliente cargado
    Cuando el técnico marca "voy en camino" con hora estimada de llegada
    Entonces el cliente recibe un mensaje por el canal configurado
    Y el mensaje incluye el nombre del técnico, la hora estimada de llegada y el nombre del negocio

  Escenario: Doble toque en menos de 60 segundos no duplica el mensaje
    Dado un trabajo agendado con teléfono de cliente cargado
    Cuando el técnico marca "voy en camino" dos veces en menos de 60 segundos
    Entonces el cliente recibe un único mensaje
