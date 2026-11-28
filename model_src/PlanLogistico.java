// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.


class PlanLogistico extends Agent {

    // ----- Parámetros -----
    String idPlan = "";
    Pedido pedido = null;
    EstrategiaLogistica estrategia = EstrategiaLogistica.SIN_DEFINIR;
    Terminal terminal = null;
    EstadoPlanLogistico estado = EstadoPlanLogistico.BORRADOR;
    boolean factible = false;
    String motivoNoFactible = "";
    double cantidadContenedores = 0;
    double costoFleteGuarda = 0;
    double costoAlmacenajeIn = 0;
    double costoAlmacenajeDiario = 0;
    double costoAlmacenajeOut = 0;
    double costoFleteCrossDock = 0;
    double costoCicloContenedor = 0;
    double costoConsolidacion = 0;
    double costoCrossDock = 0;
    double costoTerminal = 0;
    double costoTHC = 0;
    double costoDespachante = 0;
    double costoHistorico = 0;
    double costoIncremental = 0;
    double costoTotalEndToEnd = 0;

    // ----- Variables -----
    String idOrigen = "";
    double toneladas = 0;
    double diaDecision = -1;
    double diaEntregaEstimado = -1;
    boolean llegaATiempo = false;
    String politica = "";
    java.util.List<AlternativaCircuito> alternativas = new java.util.ArrayList<AlternativaCircuito>();

    // ----- Funciones -----

    void recalcularCostos() {
        costoHistorico =
              costoFleteGuarda
            + costoAlmacenajeIn
            + costoAlmacenajeDiario;

        costoIncremental =
              costoAlmacenajeOut
            + costoFleteCrossDock
            + costoCicloContenedor
            + costoConsolidacion
            + costoCrossDock
            + costoTerminal
            + costoTHC
            + costoDespachante;

        costoTotalEndToEnd =
            costoHistorico + costoIncremental;
    }
}
