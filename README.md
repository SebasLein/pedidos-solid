# pedidos-solid

Proyecto desarrollado para la actividad **GA1-AA1-EV03** de la materia Arquitectura de Software, correspondiente al **Reto de refactorización SOLID**.

## Descripción del proyecto

Este proyecto modela el caso de uso **"procesar un pedido nuevo"** dentro de un sistema de comercio electrónico, aplicando los cinco principios **SOLID** mediante separación de responsabilidades, uso de abstracciones (interfaces), inyección de dependencias por constructor y políticas de descuento intercambiables.

El flujo del caso de uso es:

1. Se recibe un `ProcesarPedidoCommand` con los datos del cliente y el total.
2. Se crea un `Pedido` a partir de esos datos.
3. Se aplica una política de descuento (`PoliticaDescuento`) sobre el total.
4. Se guarda el pedido mediante un `PedidosRepository`.
5. Se notifica al cliente mediante un `NotificadorPedido`.
6. Se retorna un `PedidoProcesado` con el id del pedido y el total final.

El punto central del ejercicio es que **`ProcesarPedidoService` nunca decide nada por sí mismo**: no construye sus propias dependencias, no usa condicionales para elegir el descuento y no conoce los detalles de persistencia o notificación. Todo eso se lo inyectan desde afuera (en este caso, desde `main`).

## Principios SOLID aplicados

| Principio                     | Cómo se aplica en este proyecto                                                                                                                                                                                                                    |
| ----------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **S — Single Responsibility** | Cada clase tiene una única razón de cambiar: `ProcesarPedidoService` solo orquesta, `DescuentoClienteVip`/`DescuentoClienteRegular` solo calculan descuento, `PedidosRepositoryEnMemoria` solo persiste, `NotificadorPedidoConsola` solo notifica. |
| **O — Open/Closed**           | Para agregar un nuevo tipo de descuento (por ejemplo, `DescuentoEstudiante`) basta crear una nueva clase que implemente `PoliticaDescuento`. No se modifica `ProcesarPedidoService`.                                                               |
| **L — Liskov Substitution**   | Cualquier implementación de `PoliticaDescuento` (VIP, Regular, o una futura) puede sustituir a otra sin romper el flujo del servicio: el contrato (`BigDecimal aplicar(BigDecimal total)`) se respeta siempre.                                     |
| **I — Interface Segregation** | Las cuatro interfaces (`ProcesarPedidoUseCase`, `PedidosRepository`, `NotificadorPedido`, `PoliticaDescuento`) tienen un único método cada una. Ningún implementador se ve forzado a definir métodos que no necesita.                              |
| **D — Dependency Inversion**  | `ProcesarPedidoService` depende exclusivamente de abstracciones, recibidas por constructor. Nunca instancia con `new` una implementación concreta de sus dependencias.                                                                             |

## Explicación breve de cada clase o interfaz

| Elemento                     | Tipo                        | Responsabilidad                                                                                                                           |
| ---------------------------- | --------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| `ProcesarPedidoCommand`      | record                      | Transporta los datos de entrada del caso de uso (clienteId, email, total).                                                                |
| `PedidoProcesado`            | record                      | Transporta el resultado del caso de uso (id del pedido, total final).                                                                     |
| `Pedido`                     | clase de dominio            | Representa el pedido. Se crea mediante el factory method `Pedido.crear(...)`.                                                             |
| `ProcesarPedidoUseCase`      | interfaz (input port)       | Contrato del caso de uso: `ejecutar(cmd)`.                                                                                                |
| `PedidosRepository`          | interfaz (output port)      | Contrato de persistencia: `guardar(pedido)`.                                                                                              |
| `NotificadorPedido`          | interfaz (output port)      | Contrato de notificación: `notificar(email, mensaje)`.                                                                                    |
| `PoliticaDescuento`          | interfaz                    | Contrato para calcular un descuento: `aplicar(total)`.                                                                                    |
| `DescuentoClienteRegular`    | clase                       | Implementación de `PoliticaDescuento` que no modifica el total.                                                                           |
| `DescuentoClienteVip`        | clase                       | Implementación de `PoliticaDescuento` que aplica 20% de descuento.                                                                        |
| `ProcesarPedidoService`      | clase (application service) | Implementa `ProcesarPedidoUseCase`. Orquesta el flujo completo, recibiendo sus tres dependencias por constructor.                         |
| `PedidosRepositoryEnMemoria` | clase                       | Implementación concreta de `PedidosRepository` (simula persistencia, imprime en consola).                                                 |
| `NotificadorPedidoConsola`   | clase                       | Implementación concreta de `NotificadorPedido` (simula envío de notificación, imprime en consola).                                        |
| `ProcesarPedidoDemo`         | clase con `main`            | Único punto del programa donde se construyen las implementaciones concretas y se decide qué política de descuento usar para cada cliente. |

## Instrucciones de ejecución

### Requisitos

- JDK 17 o superior instalado (el proyecto usa `record`, disponible desde Java 16+).

### Compilar y ejecutar desde terminal

```bash
javac -encoding UTF-8 ProcesarPedidoDemo.java
java ProcesarPedidoDemo
```

### Ejecutar desde un IDE (IntelliJ, Eclipse, VS Code)

1. Importar el archivo `ProcesarPedidoDemo.java` al proyecto.
2. Si el IDE no permite múltiples clases/interfaces públicas en un solo archivo, separar cada una en su propio archivo `.java` con el mismo nombre (el contenido no cambia, solo la organización de archivos).
3. Ejecutar la clase `ProcesarPedidoDemo` (contiene el método `main`).

## Evidencia de funcionamiento

Salida esperada al ejecutar el programa:

```
[Repositorio] Pedido guardado -> id=PED-..., cliente=CLI-001, total=200.00
[Notificador] Email a cliente.vip@example.com: Tu pedido PED-... fue procesado. Total a pagar: 160.0000
Resultado VIP -> pedidoId=PED-..., totalFinal=160.0000
------------------------------------------------
[Repositorio] Pedido guardado -> id=PED-..., cliente=CLI-002, total=150.00
[Notificador] Email a cliente.regular@example.com: Tu pedido PED-... fue procesado. Total a pagar: 150.00
Resultado Regular -> pedidoId=PED-..., totalFinal=150.00
```

Esta salida confirma:

- El cliente VIP recibe 20% de descuento (200.00 → 160.0000).
- El cliente regular paga el total sin modificar (150.00 → 150.00).
- El mismo `ProcesarPedidoService`, sin ningún cambio en su código, funciona correctamente con ambas políticas de descuento (evidencia de cumplimiento de LSP y OCP).

> Agrega aquí tu propia captura de pantalla de la terminal al ejecutar el programa, como evidencia adicional.

## Conclusiones

### Sobre los principios SOLID

Aplicar SOLID en este reto permitió construir un servicio de aplicación (`ProcesarPedidoService`) completamente desacoplado de los detalles de implementación. Gracias a la inversión de dependencias y a la inyección por constructor, es posible cambiar la política de descuento, el mecanismo de persistencia o el canal de notificación sin tocar la lógica de orquestación del caso de uso. Esto demuestra en código real el beneficio central de SOLID: un sistema más fácil de extender, probar y mantener en el tiempo.

### Sobre los patrones de diseño GoF

Los patrones GoF son soluciones reutilizables que resuelven problemas recurrentes de creación, composición y comunicación entre objetos. Su valor no está en aplicarlos por moda, sino en que, usados con criterio, reducen el acoplamiento y permiten extender el comportamiento de un sistema sin modificar código ya probado. La fuerte relación entre patrones como Strategy o Factory Method y principios como OCP y DIP confirma que SOLID y GoF no son temas aislados: los patrones son, en la práctica, formas concretas de lograr lo que SOLID propone como principio general.

### Sobre los Enterprise Integration Patterns (EIP)

Los EIP ofrecen un vocabulario común para diseñar la comunicación entre sistemas distintos de forma desacoplada, confiable y mantenible. En un panorama donde las arquitecturas de microservicios y la mensajería asíncrona (colas, eventos, tópicos) son cada vez más comunes, comprender patrones como Message Channel, Content-Based Router o Dead Letter Channel es fundamental para diseñar integraciones robustas, capaces de tolerar fallos y evolucionar sin romper a los sistemas que dependen de ellas.
