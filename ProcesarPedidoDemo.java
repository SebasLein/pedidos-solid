import java.math.BigDecimal;

public class ProcesarPedidoDemo {
    public static void main(String[] args) {

        PedidosRepository repository = new PedidosRepositoryEnMemoria();
        NotificadorPedido notificador = new NotificadorPedidoConsola();

        // --- Caso 1: cliente VIP ---
        PoliticaDescuento descuentoVip = new DescuentoClienteVip();
        ProcesarPedidoUseCase servicioVip =
                new ProcesarPedidoService(repository, notificador, descuentoVip);

        ProcesarPedidoCommand pedidoVip = new ProcesarPedidoCommand(
                "CLI-001",
                "cliente.vip@example.com",
                new BigDecimal("200.00")
        );

        PedidoProcesado resultadoVip = servicioVip.ejecutar(pedidoVip);
        System.out.println("Resultado VIP -> pedidoId=" + resultadoVip.pedidoId()
                + ", totalFinal=" + resultadoVip.totalFinal());

        System.out.println("------------------------------------------------");

        // --- Caso 2: cliente regular ---
        PoliticaDescuento descuentoRegular = new DescuentoClienteRegular();
        ProcesarPedidoUseCase servicioRegular =
                new ProcesarPedidoService(repository, notificador, descuentoRegular);

        ProcesarPedidoCommand pedidoRegular = new ProcesarPedidoCommand(
                "CLI-002",
                "cliente.regular@example.com",
                new BigDecimal("150.00")
        );

        PedidoProcesado resultadoRegular = servicioRegular.ejecutar(pedidoRegular);
        System.out.println("Resultado Regular -> pedidoId=" + resultadoRegular.pedidoId()
                + ", totalFinal=" + resultadoRegular.totalFinal());
    }
}