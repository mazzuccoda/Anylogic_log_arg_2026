// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.


class ContenedorExportacion extends Agent {

    // ----- Parámetros -----
    String idContenedor = "";
    Pedido pedido = null;
    LoteProducto lote = null;
    TipoProducto producto = TipoProducto.ACEITE;
    String material = "";
    TipoContenedor tipoContenedor = TipoContenedor.REEFER_40;
    double cantidadAsignadaTon = 0;
    double capacidadTon = 0;
    Terminal terminalDestino = null;
    EstadoContenedor estado = EstadoContenedor.CREADO;
    double costoEstimado = 0;
    boolean esCrossDock = false;
    double costoReal = 0;
    EstadoEnvio estadoEnvio = EstadoEnvio.CREADO;
    double diaCreacion = 0;
    double diaLlegadaTerminal = -1;
    double diaListoEnTerminal = -1;
    String bloqueActual = "";
    double diaEntradaBloque = -1;
    double horasEsperadasBloque = -1;
    double diaCargosCierre = -1;
    double diaEntrega = -1;
    double tiempoCargaHoras = 0;
    double tiempoViajeIdaHoras = 0;
    double tiempoDescargaHoras = 0;
    double tiempoConsolidacionHoras = 0;
    double costoFleteReal = 0;
    double costoConsolidacionReal = 0;
    double costoTotalReal;
    int idEnvio = 0;
    String codigoEnvio = "";
    Deposito depositoOrigen = null;
    double toneladas = 0;

    // ----- Variables -----
    int diasEsperaPosicion = 0;
    String idAsignacionPedido = "";
    String claveReserva = "";
    String idSitioOrigen = "";
    EstrategiaLogistica circuito = EstrategiaLogistica.SIN_DEFINIR;
    String claveReservaCapacidad = "";
    String idUbicacionOperacion = "";
    String tipoRecursoOperacion = "";
    double tiempoViajeVacioHoras = 0;
    double costoCargosReal = 0;
    double diaCargosTerminal = -1;
    java.awt.Color colorVisual = new java.awt.Color(148, 163, 184);
    java.awt.Color bordeVisual = new java.awt.Color(220, 38, 38);
    double tamanoVisual = 0;
    double dxVisual = 0;
    double dyVisual = 0;

    // ----- Codigo de arranque (StartupCode) -----
    void onStartup() {
        // Red de seguridad para un contenedor creado sin capacidad. El material es parte
        // de la identidad del producto (ADR-067) y en el startup todavia es el default,
        // asi que solo se puede cotizar cuando ya vino con material (ADR-069): quien crea
        // el contenedor le pasa la capacidad del pedido inmediatamente despues.
        if (capacidadTon <= 0 && main != null && material != null && !material.isEmpty()) {
            capacidadTon = main.obtenerCapacidadContenedorTon(producto, material);
        }
    }
}
