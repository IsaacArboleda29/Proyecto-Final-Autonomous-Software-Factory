#language: es
Característica: Gerente ve con claridad cuando un envío no pudo realizarse

  Escenario: Falta el teléfono del cliente
    Dado un trabajo agendado sin teléfono de cliente cargado
    Cuando el técnico marca "voy en camino"
    Entonces el sistema no envía ningún mensaje
    Y el error queda visible al consultar el último intento del trabajo

  Escenario: El trabajo no está en un estado válido
    Dado un trabajo ya finalizado
    Cuando el técnico marca "voy en camino"
    Entonces el sistema no envía ningún mensaje
    Y el error queda visible al consultar el último intento del trabajo

  Escenario: Consultar el último intento de un trabajo inexistente
    Cuando el gerente consulta el último intento de un trabajo inexistente
    Entonces la respuesta indica que no fue encontrado

  Escenario: Disparar el evento para un trabajo inexistente
    Cuando el técnico marca "voy en camino" para un trabajo inexistente
    Entonces la respuesta indica que no fue encontrado
