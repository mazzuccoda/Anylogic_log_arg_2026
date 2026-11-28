// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.

/**
 * Constancia de la decision del evaluador (ADR-054): que se eligio, contra que se lo
 * comparo y con que numeros. Es un registro, no un agente (ADR-077).
 */
public class PlanLogistico implements java.io.Serializable {

	private static final long serialVersionUID = 1L;

	public String idPlan = "";
	public Pedido pedido = null;
	public EstrategiaLogistica estrategia = EstrategiaLogistica.SIN_DEFINIR;
	public Terminal terminal = null;
	public EstadoPlanLogistico estado = EstadoPlanLogistico.BORRADOR;
	public boolean factible = false;
	public String motivoNoFactible = "";
	public double cantidadContenedores = 0;
	public double costoFleteGuarda = 0;
	public double costoAlmacenajeIn = 0;
	public double costoAlmacenajeDiario = 0;
	public double costoAlmacenajeOut = 0;
	public double costoFleteCrossDock = 0;
	public double costoCicloContenedor = 0;
	public double costoConsolidacion = 0;
	public double costoCrossDock = 0;
	public double costoTerminal = 0;
	public double costoTHC = 0;
	public double costoDespachante = 0;
	public double costoHistorico = 0;
	public double costoIncremental = 0;
	public double costoTotalEndToEnd = 0;

	public String idOrigen = "";
	public double toneladas = 0;
	public double diaDecision = -1;
	public double diaEntregaEstimado = -1;
	public boolean llegaATiempo = false;
	public String politica = "";
	public java.util.List<AlternativaCircuito> alternativas = new java.util.ArrayList<AlternativaCircuito>();

	public void recalcularCostos() {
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

		costoTotalEndToEnd = costoHistorico + costoIncremental;
	}

	@Override
	public String toString() {
		return idPlan;
	}
}
