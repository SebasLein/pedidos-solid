import java.math.BigDecimal;

/*
 * ============================================================
 *  RETO REFACTORIZACIÓN SOLID — Procesar Pedido
 * ============================================================
 *
 * Este archivo contiene TODAS las clases pedidas en el reto,
 * cada una documentada con qué principio SOLID está aplicando
 * y por qué.
 *
 * Para compilar y ejecutar (todo en un solo archivo):
 *   javac ProcesarPedidoDemo.java
 *   java ProcesarPedidoDemo
 *
 * Si tu IDE no permite múltiples clases top-level públicas en
 * un mismo archivo .java, simplemente separa cada clase/interfaz
 * en su propio archivo con el mismo nombre (Java lo exige si son
 * "public"). Te dejo la lógica idéntica, solo cambia la organización
 * de archivos.
 * ============================================================
 */

// ------------------------------------------------------------
// DOMINIO (se asume que ya existe, según el enunciado del reto)
// ------------------------------------------------------------

/**
 * Record de comando de entrada. Representa la intención del cliente
 * de procesar un pedido. Es inmutable (record) porque solo transporta
 * datos, no tiene comportamiento de negocio.
 */
record ProcesarPedidoCommand(String clienteId, String email, BigDecimal total) {}

/**
 * Record de salida. Representa el resultado de procesar el pedido.
 */
record PedidoProcesado(String pedidoId, BigDecimal totalFinal) {}

/**
 * Entidad de dominio simplificada. En un proyecto real viviría en su
 * propio paquete "domain", con más reglas de negocio.
 */
class Pedido {
    private final String id;
    private final String clienteId;
    private final BigDecimal total;

    private Pedido(String id, String clienteId, BigDecimal total) {
        this.id = id;
        this.clienteId = clienteId;
        this.total = total;
    }

    // Factory method estático: encapsula la creación y la generación del id.
    public static Pedido crear(String clienteId, BigDecimal total) {
        String id = "PED-" + System.nanoTime(); // simulación simple de id único
        return new Pedido(id, clienteId, total);
    }

    public String id() {
        return id;
    }

    public String clienteId() {
        return clienteId;
    }

    public BigDecimal total() {
        return total;
    }
}

// ------------------------------------------------------------
// 1. INPUT PORT — ProcesarPedidoUseCase
// ------------------------------------------------------------
/*
 * SRP: esta interfaz tiene una sola responsabilidad: declarar el
 *      contrato del caso de uso "procesar un pedido". No sabe nada
 *      de persistencia, notificaciones ni descuentos.
 * ISP: es pequeña y específica — un solo método, sin métodos que
 *      un implementador no necesite.
 */
interface ProcesarPedidoUseCase {
    PedidoProcesado ejecutar(ProcesarPedidoCommand cmd);
}

// ------------------------------------------------------------
// 2. OUTPUT PORT — PedidosRepository
// ------------------------------------------------------------
/*
 * SRP: única responsabilidad = persistir pedidos.
 * DIP: el servicio de aplicación dependerá de esta ABSTRACCIÓN,
 *      nunca de una implementación concreta (ej. MySqlPedidosRepository).
 */
interface PedidosRepository {
    void guardar(Pedido pedido);
}

// ------------------------------------------------------------
// 3. OUTPUT PORT — NotificadorPedido
// ------------------------------------------------------------
/*
 * SRP: única responsabilidad = notificar al cliente.
 * ISP: interfaz mínima, un solo método con lo justo y necesario.
 */
interface NotificadorPedido {
    void notificar(String email, String mensaje);
}

// ------------------------------------------------------------
// 4. POLÍTICA DE DESCUENTO — PoliticaDescuento
// ------------------------------------------------------------
/*
 * OCP: esta abstracción es la que permite "abrir para extensión,
 *      cerrar para modificación". Para agregar un nuevo tipo de
 *      descuento (ej. Estudiante, Black Friday), creamos una nueva
 *      clase que implemente esta interfaz — NUNCA modificamos
 *      ProcesarPedidoService.
 * LSP: cualquier implementación de PoliticaDescuento debe poder
 *      sustituir a otra sin romper el flujo del servicio. Como
 *      todas reciben un BigDecimal y devuelven un BigDecimal con
 *      la misma semántica (total con descuento aplicado), esto se
 *      cumple naturalmente.
 */
interface PoliticaDescuento {
    BigDecimal aplicar(BigDecimal total);
}

// ------------------------------------------------------------
// 5. IMPLEMENTACIÓN — DescuentoClienteRegular
// ------------------------------------------------------------
/*
 * SRP: su única razón de existir es calcular el descuento de un
 *      cliente regular (en este caso, ninguno).
 */
class DescuentoClienteRegular implements PoliticaDescuento {

    @Override
    public BigDecimal aplicar(BigDecimal total) {
        // Cliente regular: no se modifica el total.
        return total;
    }
}

// ------------------------------------------------------------
// 6. IMPLEMENTACIÓN — DescuentoClienteVip
// ------------------------------------------------------------
/*
 * SRP: su única razón de existir es calcular el descuento VIP (20%).
 * OCP en acción: esta clase pudo agregarse SIN tocar ninguna otra.
 */
class DescuentoClienteVip implements PoliticaDescuento {

    private static final BigDecimal FACTOR_DESCUENTO = new BigDecimal("0.80"); // 20% off

    @Override
    public BigDecimal aplicar(BigDecimal total) {
        return total.multiply(FACTOR_DESCUENTO);
    }
}

// ------------------------------------------------------------
// 7. APPLICATION SERVICE — ProcesarPedidoService
// ------------------------------------------------------------
/*
 * SRP: su única responsabilidad es ORQUESTAR el caso de uso:
 *      crear el pedido, aplicar el descuento, guardar y notificar.
 *      No calcula descuentos, no sabe CÓMO se guarda ni CÓMO se
 *      notifica — eso se lo delega a sus colaboradores.
 *
 * DIP: depende exclusivamente de abstracciones (PedidosRepository,
 *      NotificadorPedido, PoliticaDescuento), inyectadas por
 *      constructor. Nunca usa "new" sobre una implementación concreta.
 *
 * OCP: si necesitas un nuevo tipo de descuento, no modificas esta
 *      clase — solo creas una nueva PoliticaDescuento y la inyectas
 *      al construir el servicio.
 *
 * LSP: el servicio funciona igual sin importar qué implementación
 *      concreta de PoliticaDescuento, PedidosRepository o
 *      NotificadorPedido se le inyecte.
 *
 * Nótese que NO hay ningún if/switch/instanceof para decidir el
 * descuento: la política ya viene decidida (inyectada) desde afuera.
 */
class ProcesarPedidoService implements ProcesarPedidoUseCase {

    private final PedidosRepository repository;
    private final NotificadorPedido notificador;
    private final PoliticaDescuento politicaDescuento;

    public ProcesarPedidoService(
            PedidosRepository repository,
            NotificadorPedido notificador,
            PoliticaDescuento politicaDescuento
    ) {
        this.repository = repository;
        this.notificador = notificador;
        this.politicaDescuento = politicaDescuento;
    }

    @Override
    public PedidoProcesado ejecutar(ProcesarPedidoCommand cmd) {
        // 1. Crear el pedido (delegado a la fábrica del dominio)
        Pedido pedido = Pedido.crear(cmd.clienteId(), cmd.total());

        // 2. Aplicar el descuento (delegado a la abstracción inyectada)
        BigDecimal totalConDescuento = politicaDescuento.aplicar(cmd.total());

        // 3. Guardar el pedido (delegado a la abstracción inyectada)
        repository.guardar(pedido);

        // 4. Notificar al cliente (delegado a la abstracción inyectada)
        String mensaje = "Tu pedido " + pedido.id() +
                " fue procesado. Total a pagar: " + totalConDescuento;
        notificador.notificar(cmd.email(), mensaje);

        // 5. Retornar el resultado
        return new PedidoProcesado(pedido.id(), totalConDescuento);
    }
}

// ------------------------------------------------------------
// IMPLEMENTACIONES CONCRETAS DE LOS OUTPUT PORTS
// (simulan persistencia y notificación real; en producción serían
//  un repositorio JPA, una cola, un proveedor de email, etc.)
// ------------------------------------------------------------

class PedidosRepositoryEnMemoria implements PedidosRepository {
    @Override
    public void guardar(Pedido pedido) {
        System.out.println("[Repositorio] Pedido guardado -> id=" + pedido.id()
                + ", cliente=" + pedido.clienteId()
                + ", total=" + pedido.total());
    }
}

class NotificadorPedidoConsola implements NotificadorPedido {
    @Override
    public void notificar(String email, String mensaje) {
        System.out.println("[Notificador] Email a " + email + ": " + mensaje);
    }
}

// ------------------------------------------------------------
// MAIN — aquí, y solo aquí, se decide qué implementaciones usar.
// ------------------------------------------------------------
/*
 * Este es el único lugar del programa donde se usa "new" sobre
 * clases concretas y donde se decide qué PoliticaDescuento aplicar
 * para cada cliente. ProcesarPedidoService jamás se entera de esta
 * decisión: solo recibe la política ya elegida.
 */
