// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.

/**
 * Identidad comercial y productiva de un lote (ADR-023): el saldo fisico vive en sus capas
 * del inventario. No tiene conducta propia, por eso es una clase Java y no un tipo de
 * agente: libera un lugar de los 10 que admite PLE (ADR-077).
 */
public class LoteProducto implements java.io.Serializable {

	private static final long serialVersionUID = 1L;

	private final Main modelo;

	public int idLote = 0;
	public TipoProducto producto = TipoProducto.JUGO;
	public double toneladasIniciales = 0;
	public double diaProduccion = 0;
	public EstadoLote estado = EstadoLote.EN_PLANTA;
	public com.anylogic.engine.Agent ubicacionActual = null;
	public double diaReserva = -1;
	public String cliente = "";
	public String calidad = "";
	public String material = "";
	public double toneladasObjetivo = 0;
	public EstadoComercialLote estadoComercial = EstadoComercialLote.ABIERTO;
	public boolean esStockInicial = false;

	public LoteProducto(Main modelo) {
		this.modelo = modelo;
	}

	public double getToneladasLibres() {
		return Math.max(0, getToneladasDisponibles() - getToneladasReservadas());
	}

	public double getToneladasDisponibles() {
		return modelo.inventario.stockLote(idLote);
	}

	public double getToneladasReservadas() {
		return modelo.inventario.reservadoLote(idLote);
	}

	@Override
	public String toString() {
		return "Lote " + idLote + " " + producto + " " + material;
	}
}
