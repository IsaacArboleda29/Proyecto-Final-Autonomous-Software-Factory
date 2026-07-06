#language: es
Característica: PO/gerente edita el texto del mensaje sin depender de un despliegue

  Escenario: El PO edita el texto y el siguiente envío lo usa sin despliegue
    Dado una plantilla de mensaje activa
    Cuando el PO o gerente edita su texto y guarda el cambio
    Entonces la siguiente consulta de la plantilla activa devuelve el texto actualizado

  Escenario: El historial de versiones permanece visible
    Dado una plantilla de mensaje activa
    Cuando el PO o gerente edita su texto y guarda el cambio
    Entonces el historial de la plantilla muestra ambas versiones

  Escenario: Consultar una plantilla inexistente
    Cuando se consulta una plantilla que nunca fue creada
    Entonces la respuesta indica que la plantilla no fue encontrada
