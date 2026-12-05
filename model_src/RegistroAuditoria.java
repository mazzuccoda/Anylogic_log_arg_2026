// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.

/**
 * Registro y exportacion de la auditoria de red (ADR-070, ADR-078): arma las filas de decisiones,
 * arcos, costos e inventario, las entrega a AuditoriaRed y escribe manifiesto, esquema y
 * acumulados al cierre. No decide nada: lee el estado del modelo.
 */
public class RegistroAuditoria implements java.io.Serializable {

	private static final long serialVersionUID = 1L;

	private final Main modelo;

	public long secuenciaArcoAuditoria = 0;
	public java.util.LinkedHashMap<String, Double> stockInicialDelDia = new java.util.LinkedHashMap<String, Double>();
	public java.util.LinkedHashMap<String, Long> motivosAuditoria = new java.util.LinkedHashMap<String, Long>();
	public java.util.LinkedHashMap<String, double[]> arcosAuditoria = new java.util.LinkedHashMap<String, double[]>();
	public java.util.LinkedHashMap<String, Double> costoRealPorAsignacion = new java.util.LinkedHashMap<String, Double>();
	public int descuadresInventarioAuditoria = 0;
	public long decisionesAuditadas = 0;
	public long alternativasElegidasAuditadas = 0;
	public double sobrecostoVsMasBarataAuditoria = 0;

	public RegistroAuditoria(Main modelo) {
		this.modelo = modelo;
	}

	public void abrirAuditoriaRed() {
		// ADR-064: abre las tablas de auditoria de la corrida. El nivel es del escenario: en el
		// barrido son mil corridas y la auditoria completa escribe decenas de miles de filas por
		// corrida, asi que el default es DESACTIVADA y el modelo decide igual con auditoria o sin
		// ella (V-AUD-10).
		modelo.auditoria.nivel = modelo.nivelAuditoriaRed;

		if (!modelo.auditoria.activa()) {
		    return;
		}

		// run_id es la clave que hace que dos corridas puedan convivir en la misma tabla. Es
		// deterministico a proposito: dos corridas iguales tienen que dar tablas iguales.
		modelo.auditoria.runId = modelo.idEscenario + "-R" + modelo.replica;

		modelo.auditoria.directorio = "resultados";

		new java.io.File(modelo.auditoria.directorio).mkdirs();

		modelo.auditoria.abrir(AuditoriaRed.DECISIONES, RegistroDecisionAlternativa.encabezadoCsv());
		modelo.auditoria.abrir(AuditoriaRed.ASIGNACIONES, AsignacionPedido.encabezadoCsv());
		modelo.auditoria.abrir(AuditoriaRed.ARCOS, RegistroEjecucionArco.encabezadoCsv());
		modelo.auditoria.abrir(AuditoriaRed.COSTOS, encabezadoCostosEventos());
		modelo.auditoria.abrir(AuditoriaRed.INVENTARIO, SnapshotInventario.encabezadoCsv());
	}

	public String encabezadoCostosEventos() {
		// Encabezado de costos_eventos. La tabla es una vista de RegistroCostos y no una segunda
		// lista de cargos: si fueran dos fuentes, reconciliarlas solo probaria que dos
		// exportaciones coinciden, no que el modelo cobro una sola vez (ADR-064).
		return "run_id,escenario,replica,id_costo,dia,dia_campania,tipo_contable,categoria,"
		    + "codigo_pedido,id_asignacion,id_decision,id_contenedor,id_lote,producto,material,circuito,"
		    + "origen,destino,sitio,proveedor,unidad,cantidad,tarifa,importe_usd,id_operacion,"
		    + "alcance,es_incremental,motivo,fecha";
	}

	public void exportarCostosEventos() {
		// costos_eventos sale del mismo registro que paga la campania (ADR-052). La asignacion y la
		// decision no se guardan en el cargo: se resuelven aca por el contenedor, que ya lleva
		// idAsignacionPedido. Un cargo del lote (almacenaje, IN, flete de guarda) no pertenece a
		// ninguna asignacion y su alcance queda declarado como LOTE en vez de repartirse.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		costoRealPorAsignacion.clear();

		if (!modelo.registro.guardarDetalle) {
		    modelo.traceln(
		        "Auditoria de red: el registro de costos corre sin detalle, costos_eventos"
		        + " queda vacio y asignaciones_elegidas informa costo real cero.");
		    return;
		}

		java.util.LinkedHashMap<String, String> asignacionDeContenedor =
		    new java.util.LinkedHashMap<String, String>();

		java.util.LinkedHashMap<String, String> materialDeContenedor =
		    new java.util.LinkedHashMap<String, String>();

		java.util.LinkedHashMap<String, String> decisionDeAsignacion =
		    new java.util.LinkedHashMap<String, String>();

		java.util.LinkedHashMap<String, Double> diaDecisionDePedido =
		    new java.util.LinkedHashMap<String, Double>();

		// Material por lote (ADR-067/071): el cargo solo lleva idLote, asi que el material se
		// resuelve aca contra el agente, igual que la asignacion se resuelve contra el contenedor.
		java.util.LinkedHashMap<String, String> materialDeLote =
		    new java.util.LinkedHashMap<String, String>();

		for (LoteProducto lote : modelo.lotes) {
		    materialDeLote.put("" + lote.idLote, lote.material);
		}

		for (Pedido pedido : modelo.pedidos) {

		    for (AsignacionPedido asignacion : pedido.asignaciones) {

		        decisionDeAsignacion.put(asignacion.idAsignacion, asignacion.idDecision);

		        Double primera = diaDecisionDePedido.get(pedido.codigoPedido);

		        if (primera == null || asignacion.diaAsignacion < primera) {
		            diaDecisionDePedido.put(pedido.codigoPedido, asignacion.diaAsignacion);
		        }
		    }

		    for (ContenedorExportacion contenedor : pedido.contenedores) {
		        asignacionDeContenedor.put(
		            contenedor.idContenedor, contenedor.idAsignacionPedido);
		        materialDeContenedor.put(
		            contenedor.idContenedor, contenedor.material);
		    }
		}

		for (RegistroCostos.Cargo cargo : modelo.registro.detalle()) {

		    String idAsignacion =
		        cargo.codigoContenedor == null || cargo.codigoContenedor.isEmpty()
		        ? ""
		        : asignacionDeContenedor.get(cargo.codigoContenedor);

		    if (idAsignacion == null) {
		        idAsignacion = "";
		    }

		    // Material del cargo (ADR-067/071): por contenedor si es un cargo de contenedor, si no
		    // por lote (almacenaje, IN, flete de guarda). Un cargo de alcance RED (oportunidad del
		    // frio propio, penalidad de sobrecarga) no tiene material: es de toda la red.
		    String material =
		        cargo.codigoContenedor != null && !cargo.codigoContenedor.isEmpty()
		        ? materialDeContenedor.get(cargo.codigoContenedor)
		        : (cargo.idLote != null && !cargo.idLote.isEmpty()
		            ? materialDeLote.get(cargo.idLote)
		            : null);

		    if (material == null) {
		        material = "";
		    }

		    String idDecision =
		        idAsignacion.isEmpty() ? "" : decisionDeAsignacion.get(idAsignacion);

		    if (idDecision == null) {
		        idDecision = "";
		    }

		    String alcance =
		        !idAsignacion.isEmpty()
		        ? "CONTENEDOR"
		        : (cargo.codigoPedido != null && !cargo.codigoPedido.isEmpty()
		            ? "PEDIDO"
		            : (cargo.idLote != null && !cargo.idLote.isEmpty() ? "LOTE" : "RED"));

		    // Incremental es el cargo devengado desde que el pedido comprometio producto: antes de
		    // esa fecha el costo existia igual y el evaluador lo trata como hundido (ADR-054).
		    Double diaDecision =
		        cargo.codigoPedido == null ? null : diaDecisionDePedido.get(cargo.codigoPedido);

		    boolean incremental =
		        diaDecision != null && cargo.dia >= diaDecision.doubleValue() - 0.0001;

		    if (!idAsignacion.isEmpty()) {

		        Double acumulado = costoRealPorAsignacion.get(idAsignacion);

		        costoRealPorAsignacion.put(
		            idAsignacion,
		            (acumulado == null ? 0 : acumulado.doubleValue()) + cargo.importe);
		    }

		    modelo.auditoria.escribir(
		        AuditoriaRed.COSTOS,
		        AuditoriaRed.txt(modelo.auditoria.runId) + "," + AuditoriaRed.txt(modelo.idEscenario) + ","
		        + AuditoriaRed.ent(modelo.replica) + "," + AuditoriaRed.ent(cargo.id) + ","
		        + AuditoriaRed.num(cargo.dia) + "," + AuditoriaRed.ent((long) Math.floor(cargo.dia))
		        + "," + AuditoriaRed.txt("" + cargo.tipo) + ","
		        + AuditoriaRed.txt("" + cargo.categoria) + ","
		        + AuditoriaRed.txt(cargo.codigoPedido) + "," + AuditoriaRed.txt(idAsignacion) + ","
		        + AuditoriaRed.txt(idDecision) + "," + AuditoriaRed.txt(cargo.codigoContenedor) + ","
		        + AuditoriaRed.txt(cargo.idLote) + "," + AuditoriaRed.txt("" + cargo.producto) + ","
		        + AuditoriaRed.txt(material) + ","
		        + AuditoriaRed.txt("" + cargo.estrategia) + "," + AuditoriaRed.txt(cargo.origen) + ","
		        + AuditoriaRed.txt(cargo.destino) + "," + AuditoriaRed.txt(cargo.sitio) + ","
		        + AuditoriaRed.txt(cargo.proveedor) + "," + AuditoriaRed.txt("" + cargo.unidad) + ","
		        + AuditoriaRed.num(cargo.cantidad) + "," + AuditoriaRed.num(cargo.tarifa) + ","
		        + AuditoriaRed.num(cargo.importe) + "," + AuditoriaRed.txt(cargo.idOperacion) + ","
		        + AuditoriaRed.txt(alcance) + "," + AuditoriaRed.si(incremental) + ","
		        + AuditoriaRed.txt(cargo.motivo) + ","
		        + AuditoriaRed.txt(AuditoriaRed.fecha(Math.floor(cargo.dia))));
		}
	}

	public void exportarAsignacionesElegidas() {
		// asignaciones_elegidas sale de AsignacionPedido, que ya es la unidad de compromiso del
		// pedido (ADR-055): no hay una lista paralela de asignaciones auditadas que pueda quedar
		// desincronizada. Se escribe al cierre porque el ciclo real y el costo recien existen ahi.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		for (Pedido pedido : modelo.pedidos) {

		    for (AsignacionPedido asignacion : pedido.asignaciones) {

		        int creados = 0;
		        int entregados = 0;

		        for (ContenedorExportacion contenedor : pedido.contenedores) {

		            if (!asignacion.idAsignacion.equals(contenedor.idAsignacionPedido)) {
		                continue;
		            }

		            creados++;

		            if (contenedor.estado == EstadoContenedor.EXPORTADO) {
		                entregados++;
		            }
		        }

		        Double costoReal = costoRealPorAsignacion.get(asignacion.idAsignacion);

		        modelo.auditoria.escribir(
		            AuditoriaRed.ASIGNACIONES,
		            asignacion.toCsv(
		                modelo.auditoria.runId, modelo.idEscenario, modelo.replica,
		                costoReal == null ? 0 : costoReal.doubleValue(),
		                creados, entregados));
		    }
		}
	}

	public void cerrarAuditoriaRed() {
		// Cierre de la auditoria: las tablas que solo existen al final (asignaciones y costos), las
		// reconciliaciones y el manifiesto que el tablero web va a leer para saber que hay. Corre al
		// terminar la corrida y no el ultimo dia de campania: el flujo sigue moviendo envios despues
		// del ultimo paso diario y esos arcos tambien son hechos de la corrida.
		if (!modelo.auditoria.activa() || modelo.auditoria.cerrada) {
		    return;
		}

		exportarCostosEventos();
		exportarAsignacionesElegidas();
		exportarAcumuladosSitio();
		reconciliarAuditoriaRed();
		escribirManifiestoAuditoria();
		escribirEsquemaAuditoria();

		modelo.auditoria.cerrar();

		modelo.traceln(resumenAuditoriaRed());
		modelo.traceln(modelo.auditoria.resumen());
	}

	public String encabezadoAcumuladosSitio() {
		// Acumulados de campania por sitio (MOD_Revision_Agentes_Logica_Codigo, D2). Formato largo:
		// un indicador nuevo es una fila mas, no una columna, y el esquema del tablero no cambia.
		return "run_id,escenario,replica,tipo_ubicacion,ubicacion,indicador,valor";
	}

	public void exportarAcumuladosSitio() {
		// Consolidacion y cross dock por planta, deposito y terminal, y rebalanceo de la red: son
		// contadores de cierre que no viven en las siete tablas de auditoria. Se escriben al final de
		// la corrida, en una tabla aparte, para no tocar las siete tablas de la linea base.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		modelo.auditoria.abrir(AuditoriaRed.ACUMULADOS, encabezadoAcumuladosSitio());

		escribirAcumulado("PLANTA", "PLANTA", "toneladas_consolidadas", modelo.planta.toneladasConsolidadas);
		escribirAcumulado("PLANTA", "PLANTA", "contenedores_consolidados", modelo.planta.contenedoresConsolidados);
		escribirAcumulado("PLANTA", "PLANTA", "costo_consolidacion_usd", modelo.planta.costoConsolidacionAcumulado);

		for (Deposito deposito : modelo.depositos) {
		    String id = deposito.idUbicacion;

		    escribirAcumulado("DEPOSITO", id, "toneladas_consolidadas", deposito.toneladasConsolidadas);
		    escribirAcumulado("DEPOSITO", id, "contenedores_consolidados", deposito.contenedoresConsolidados);
		    escribirAcumulado("DEPOSITO", id, "costo_consolidacion_usd", deposito.costoConsolidacionAcumulado);
		    escribirAcumulado("DEPOSITO", id, "contenedores_cross_dock", deposito.contenedoresCrossDock);
		    escribirAcumulado("DEPOSITO", id, "costo_cross_dock_usd", deposito.costoCrossDockAcumulado);
		}

		for (Terminal terminal : modelo.terminales) {
		    String id = terminal.idUbicacion;

		    escribirAcumulado("TERMINAL", id, "toneladas_consolidadas", terminal.toneladasConsolidadas);
		    escribirAcumulado("TERMINAL", id, "costo_consolidacion_usd", terminal.costoConsolidacionAcumulado);
		}

		escribirAcumulado("RED", "RED", "toneladas_rebalanceadas_entre_depositos",
		    modelo.toneladasRebalanceadasEntreDepositos);
		escribirAcumulado("RED", "RED", "rebalanceos_sin_destino", modelo.rebalanceosSinDestino);
	}

	public void escribirAcumulado(String tipoUbicacion, String ubicacion, String indicador, double valor) {
		modelo.auditoria.escribir(
		    AuditoriaRed.ACUMULADOS,
		    modelo.auditoria.runId + "," + modelo.idEscenario + "," + modelo.replica + "," + tipoUbicacion + ","
		        + ubicacion + "," + indicador + "," + AuditoriaRed.num(valor));
	}

	public double sumaDepositos(java.util.function.ToDoubleFunction<Deposito> valor) {
		double total = 0;

		for (Deposito deposito : modelo.depositos) {
		    total += valor.applyAsDouble(deposito);
		}

		return total;
	}

	public double sumaTerminales(java.util.function.ToDoubleFunction<Terminal> valor) {
		double total = 0;

		for (Terminal terminal : modelo.terminales) {
		    total += valor.applyAsDouble(terminal);
		}

		return total;
	}

	public void escribirManifiestoAuditoria() {
		// Manifiesto de la corrida: que tablas hay, cuantas filas y con que claves se unen. Lo
		// escribe el modelo y no un documento aparte para que el esquema no pueda quedar viejo: el
		// tablero web lee esto, no una convencion.
		java.io.PrintWriter salida = null;

		try {
		    salida =
		        new java.io.PrintWriter(
		            modelo.auditoria.directorio + "/manifiesto_auditoria_" + modelo.auditoria.runId + ".json",
		            "UTF-8");

		    salida.println("{");
		    salida.println("  \"run_id\": \"" + modelo.auditoria.runId + "\",");
		    salida.println("  \"version_esquema\": \"" + AuditoriaRed.VERSION_ESQUEMA + "\",");
		    salida.println("  \"escenario\": \"" + modelo.idEscenario + "\",");
		    salida.println("  \"replica\": " + modelo.replica + ",");
		    salida.println("  \"nivel_auditoria\": \"" + modelo.auditoria.nivel + "\",");
		    salida.println("  \"duracion_campania_dias\": " + modelo.duracionCampaniaDias + ",");
		    salida.println(
		        "  \"fecha_inicio_campania\": \"" + modelo.fechaInicioCampaniaEfectiva + "\",");
		    salida.println("  \"generado\": \"" + new java.util.Date() + "\",");
		    salida.println("  \"tablas\": {");

		    String[] tablas = {
		        AuditoriaRed.DECISIONES, AuditoriaRed.ASIGNACIONES, AuditoriaRed.ARCOS,
		        AuditoriaRed.COSTOS, AuditoriaRed.INVENTARIO, AuditoriaRed.ACUMULADOS
		    };

		    for (int i = 0; i < tablas.length; i++) {
		        salida.println(
		            "    \"" + tablas[i] + "\": {\"archivo\": \"" + tablas[i] + ".csv\","
		            + " \"filas\": " + modelo.auditoria.filasDe(tablas[i]) + "},");
		    }

		    salida.println(
		        "    \"" + AuditoriaRed.CAPACIDAD + "\": {\"archivo\":"
		        + " \"capacidad_por_dia.csv\", \"filas\": -1}");

		    salida.println("  },");
		    salida.println("  \"claves\": {");
		    salida.println("    \"decisiones_alternativas\": [\"run_id\", \"id_alternativa\"],");
		    salida.println("    \"asignaciones_elegidas\": [\"run_id\", \"id_asignacion\"],");
		    salida.println("    \"ejecucion_arcos\": [\"run_id\", \"id_evento_arco\"],");
		    salida.println("    \"costos_eventos\": [\"run_id\", \"id_costo\"],");
		    salida.println(
		        "    \"acumulados_sitio\": [\"run_id\", \"tipo_ubicacion\", \"ubicacion\","
		        + " \"indicador\"],");
		    salida.println(
		        "    \"snapshot_inventario\": [\"run_id\", \"dia\", \"ubicacion\","
		        + " \"producto\"],");
		    salida.println(
		        "    \"snapshot_capacidad_recursos\": [\"run_id\", \"dia\","
		        + " \"tipo_recurso\", \"ubicacion\"]");
		    salida.println("  }");
		    salida.println("}");

		} catch (java.io.IOException e) {
		    modelo.traceln("No se pudo escribir el manifiesto de auditoria: " + e.getMessage());

		} finally {

		    if (salida != null) {
		        salida.close();
		    }
		}
	}

	public void fotografiarStockInicialDelDia() {
		// Stock de cada nodo antes de que el dia haga nada. Sin esta foto el balance diario se
		// derivaria del propio stock final y C-12 no podria fallar nunca (ADR-064).
		if (!modelo.auditoria.activa()) {
		    return;
		}

		stockInicialDelDia.clear();

		modelo.inventario.reiniciarFlujoDia();

		for (TipoProducto producto : TipoProducto.values()) {

		    stockInicialDelDia.put(
		        "PLANTA|" + producto, modelo.inventario.stock("PLANTA", producto));

		    for (Deposito deposito : modelo.depositos) {
		        stockInicialDelDia.put(
		            deposito.idUbicacion + "|" + producto,
		            modelo.inventario.stock(deposito.idUbicacion, producto));
		    }

		    for (Terminal terminal : modelo.terminales) {
		        stockInicialDelDia.put(
		            terminal.idUbicacion + "|" + producto,
		            modelo.inventario.stock(terminal.idUbicacion, producto));
		    }
		}
	}

	public void tomarSnapshotInventarioDelDia() {
		// Foto diaria del inventario por nodo y producto, con el balance del dia (C-12):
		//
		//     stock inicial + ingresos - egresos = stock final
		//
		// validarInventario() ya verificaba el total de la red; esto lo verifica por nodo, que es
		// donde se ve un deposito lleno o un nodo que pierde producto.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		int dia = modelo.diaCampania();

		for (TipoProducto producto : TipoProducto.values()) {

		    for (int i = 0; i <= modelo.depositos.size() + modelo.terminales.size(); i++) {

		        String idUbicacion;
		        String tipoUbicacion;
		        double capacidad;
		        double costoTnDia;

		        if (i == 0) {
		            idUbicacion = "PLANTA";
		            tipoUbicacion = "PLANTA";
		            capacidad = modelo.planta.getCapacidad(producto);
		            costoTnDia = 0;

		        } else if (i <= modelo.depositos.size()) {
		            Deposito deposito = modelo.depositos.get(i - 1);
		            idUbicacion = deposito.idUbicacion;
		            tipoUbicacion = "DEPOSITO";
		            capacidad = deposito.getCapacidad(producto);
		            costoTnDia = deposito.getTarifaAlmacenamiento(producto);

		        } else {
		            Terminal terminal = modelo.terminales.get(i - 1 - modelo.depositos.size());
		            idUbicacion = terminal.idUbicacion;
		            tipoUbicacion = "TERMINAL";
		            capacidad = 0;
		            costoTnDia = 0;
		        }

		        double stock = modelo.inventario.stock(idUbicacion, producto);
		        double ingresos = modelo.inventario.ingresosDia(idUbicacion, producto);
		        double egresos = modelo.inventario.egresosDia(idUbicacion, producto);

		        Double inicial = stockInicialDelDia.get(idUbicacion + "|" + producto);

		        if (stock <= 0.0001 && ingresos <= 0.0001 && egresos <= 0.0001) {
		            continue;
		        }

		        SnapshotInventario fila = new SnapshotInventario();

		        fila.runId = modelo.auditoria.runId;
		        fila.escenario = modelo.idEscenario;
		        fila.replica = modelo.replica;
		        fila.dia = dia;
		        fila.ubicacion = idUbicacion;
		        fila.tipoUbicacion = tipoUbicacion;
		        fila.producto = "" + producto;
		        fila.capacidadTn = capacidad;
		        fila.stockInicialDiaTn = inicial == null ? 0 : inicial.doubleValue();
		        fila.stockFisicoTn = stock;
		        fila.stockLibreTn = modelo.inventario.libre(idUbicacion, producto);
		        fila.stockReservadoPedidosTn = modelo.inventario.reservado(idUbicacion, producto);
		        fila.stockEnTransitoEntradaTn = modelo.toneladasEnTransitoHacia(idUbicacion, producto);
		        fila.ingresosDiaTn = ingresos;
		        fila.egresosDiaTn = egresos;
		        fila.produccionDiaTn =
		            "PLANTA".equals(idUbicacion) ? modelo.datos.produccionDelDia(dia, producto) : 0;
		        fila.ocupacionPct = capacidad <= 0 ? 0 : 100.0 * stock / capacidad;
		        fila.costoAlmacenajeDiaUsd = stock * costoTnDia;
		        fila.lotesAbiertos = modelo.inventario.cantidadLotes(idUbicacion, producto);

		        double masAntiguo = 0;
		        double sumaDias = 0;
		        double sumaTn = 0;

		        for (Capa capa : modelo.inventario.fifo(idUbicacion, producto)) {
		            double antiguedad = Math.max(0, modelo.time() - capa.diaIngreso);
		            masAntiguo = Math.max(masAntiguo, antiguedad);
		            sumaDias += antiguedad * capa.toneladas;
		            sumaTn += capa.toneladas;
		        }

		        fila.loteMasAntiguoDias = masAntiguo;
		        fila.diasStockPromedio = sumaTn <= 0.0001 ? 0 : sumaDias / sumaTn;

		        // El viaje reserva su carga en el origen con clave VIAJE| (ADR-061): lo que ya esta
		        // comprometido para salir no es stock libre del nodo.
		        fila.stockReservadoViajesTn = 0;
		        fila.stockEnTransitoSalidaTn = 0;

		        for (ViajeProducto viaje : modelo.viajesProducto) {

		            if (viaje.producto != producto) {
		                continue;
		            }

		            if (viaje.origen.equals(idUbicacion) && !viaje.stockRetiradoOrigen && viaje.vivo()) {
		                fila.stockReservadoViajesTn += viaje.toneladas;
		            }

		            if (viaje.origen.equals(idUbicacion) && viaje.enTransito()) {
		                fila.stockEnTransitoSalidaTn += viaje.toneladas;
		            }
		        }

		        if (Math.abs(fila.descuadre()) > 0.001) {
		            descuadresInventarioAuditoria++;
		            modelo.error(
		                "C-12: el balance de " + idUbicacion + " " + producto + " el dia " + dia
		                + " no cierra: inicial " + fila.stockInicialDiaTn
		                + " + ingresos " + fila.ingresosDiaTn
		                + " - egresos " + fila.egresosDiaTn
		                + " != final " + fila.stockFisicoTn);
		        }

		        modelo.auditoria.escribir(AuditoriaRed.INVENTARIO, fila.toCsv());
		    }
		}
	}

	public void etiquetarAlternativas(String idDecision, java.util.List<AlternativaCircuito> alternativas) {
		// Identidad de cada alternativa de la ronda (ADR-064). Se etiqueta despues de generarlas y
		// antes de ejecutar, asi la asignacion puede apuntar a la alternativa exacta que la creo.
		for (int i = 0; i < alternativas.size(); i++) {
		    alternativas.get(i).idAlternativa = idDecision + "-A" + (i + 1);
		}
	}

	public double[] componentesCicloFisico(Pedido pedido, String idOrigen, EstrategiaLogistica circuito, boolean esCrossDock, double toneladas) {
		// Las mismas componentes que suma horasCicloFisico(), separadas para poder auditar el
		// tiempo por etapa. No se refactoriza horasCicloFisico() para que las use: cambiar el orden
		// de una suma de doubles cambia el ultimo decimal, y el evaluador decide con ese numero.
		// La suma se verifica contra el original antes de escribirla (C-13).
		boolean granel = circuito == EstrategiaLogistica.CONSOLIDACION_TERMINAL;

		String terminal = pedido.puertoSalida.idUbicacion;

		double velocidad = modelo.datos.escenario.velocidadCamionKmh;

		DatosEntrada.Ubicacion origen = modelo.datos.ubicacion(idOrigen);

		DatosEntrada.Ubicacion puerto = modelo.datos.ubicacion(terminal);

		double distancia = modelo.datos.distanciaKm(idOrigen, terminal);

		double[] componentes = new double[6];

		componentes[0] = esCrossDock ? modelo.datos.distanciaKm("PLANTA", idOrigen) / velocidad : 0;

		componentes[1] =
		    granel
		    ? toneladas / origen.velocidadCargaTnHora
		    : toneladas / origen.velocidadConsolidacionTnHora;

		componentes[2] = granel ? 0 : distancia / velocidad;

		componentes[3] = distancia / velocidad;

		componentes[4] = toneladas / puerto.velocidadDescargaTnHora;

		componentes[5] = granel ? toneladas / puerto.velocidadConsolidacionTnHora : 0;

		return componentes;
	}

	public RegistroDecisionAlternativa filaDecision(Pedido pedido, AlternativaCircuito alternativa) {
		// La parte de la fila que describe al pedido, la alternativa y lo que el modelo veia
		// cuando la evaluo. Nada de esto se calcula: se lee de donde ya estaba.
		RegistroDecisionAlternativa fila = new RegistroDecisionAlternativa();

		fila.runId = modelo.auditoria.runId;
		fila.escenario = modelo.idEscenario;
		fila.replica = modelo.replica;
		fila.diaSimulacion = modelo.time();
		fila.diaCampania = modelo.diaCampania();
		fila.politicaSeleccion = "" + modelo.politicaSeleccion;
		fila.criterioOrden =
		    (modelo.datos.escenario.servicioMinimoProyectado > 0 ? "servicio_y_" : "")
		    + (modelo.decideEndToEnd() ? "menor_costo_unitario_end_to_end" : "menor_costo_unitario_incremental");

		fila.codigoPedido = pedido.codigoPedido;
		fila.producto = "" + pedido.producto;
		fila.tipoContenedor = "" + pedido.tipoContenedor;
		fila.terminal = pedido.puertoSalida.idUbicacion;
		fila.estadoPedidoAntes = "" + pedido.estado;
		fila.toneladasSolicitadas = pedido.toneladasSolicitadas;
		fila.toneladasEntregadasPrevias = pedido.toneladasEntregadas;
		fila.toneladasEnProcesoPrevias = pedido.toneladasDespachadas - pedido.toneladasEntregadas;
		fila.toneladasReservadasPrevias = pedido.toneladasReservadas;
		fila.toneladasPendientesAsignar = pedido.toneladasPendientesAsignar();
		fila.contenedoresPendientesEstimados =
		    modelo.contenedoresNecesarios(pedido.producto, pedido.material, pedido.toneladasPendientesAsignar());
		fila.diaConocimiento = pedido.diaConocimiento;
		fila.diaAperturaRetiro = pedido.diaAperturaRetiroVacio;
		fila.diaCutoff = pedido.fechaLimiteTerminal;
		fila.diasHastaCutoff = pedido.fechaLimiteTerminal - modelo.time();
		fila.cantidadOrigenesPrevios = pedido.asignaciones.size();

		fila.circuito = "" + alternativa.circuito;
		fila.esCrossDock = alternativa.esCrossDock;
		fila.origenStock = alternativa.idOrigen;
		fila.sitioEstiba = alternativa.sitioEstiba;
		fila.destinoFinal = pedido.puertoSalida.idUbicacion;
		fila.requiereFlotaProducto = alternativa.requiereFlotaProducto;
		fila.requierePortacontenedor =
		    alternativa.circuito != EstrategiaLogistica.CONSOLIDACION_TERMINAL;
		fila.requierePosicion = !alternativa.esCrossDock;
		fila.tipoRecursoCapacidad = alternativa.tipoRecursoCapacidad;
		fila.ubicacionRecursoCapacidad = alternativa.idUbicacionCapacidad;

		fila.stockFisicoOrigenTn = modelo.inventario.stock(alternativa.idOrigen, pedido.producto, pedido.material);
		fila.stockLibreOrigenTn = modelo.inventario.libre(alternativa.idOrigen, pedido.producto, pedido.material);
		fila.stockReservadoOrigenTn = modelo.inventario.reservado(alternativa.idOrigen, pedido.producto, pedido.material);
		fila.stockEnTransitoHaciaOrigenTn =
		    modelo.toneladasEnTransitoHacia(alternativa.idOrigen, pedido.producto);

		Deposito sitio = modelo.buscarDeposito(alternativa.sitioEstiba);

		if (sitio != null) {
		    fila.espacioFisicoSitioTn = sitio.getEspacioDisponible(pedido.producto);
		    fila.espacioEfectivoSitioTn = modelo.espacioDisponibleEfectivo(sitio, pedido.producto);
		    fila.ocupacionSitioPct =
		        sitio.getCapacidad(pedido.producto) <= 0
		        ? 0
		        : 100.0 * modelo.inventario.stock(sitio.idUbicacion, pedido.producto)
		            / sitio.getCapacidad(pedido.producto);
		}

		fila.cupoCrossdockLibreCont =
		    alternativa.esCrossDock
		    ? (int) Math.round(modelo.capacidadCrossDockLibre(alternativa.idOrigen))
		    : 0;
		fila.posicionesDisponiblesAntesCutoff = alternativa.contenedoresConCapacidad;
		fila.flotaProductoDisponible = modelo.flotaProductoLibreHoy();
		fila.primeraSalidaFlota = alternativa.primeraSalidaProducto;
		fila.ultimaLlegadaFlota = alternativa.ultimaLlegadaProducto;
		fila.esperaFlotaDias = alternativa.esperaFlotaDias;
		fila.portacontenedoresLibres = (int) Math.round(modelo.flotaPortacontenedores.idle());
		fila.portacontenedoresOcupados = (int) Math.round(modelo.flotaPortacontenedores.busy());

		fila.toneladasSinRestriccionCapacidad = alternativa.toneladasSinRestriccionCapacidad;
		fila.toneladasFactibles = alternativa.toneladas;
		fila.contenedoresFactibles = alternativa.contenedores;
		fila.contenedoresConCapacidad = alternativa.contenedoresConCapacidad;
		fila.viajesProductoRequeridos = modelo.viajesNecesariosCamion(alternativa.toneladas);
		fila.viajesProductoFactibles = alternativa.viajesFactiblesPorFlota;
		fila.esAsignacionParcial =
		    alternativa.toneladas + 0.0001 < pedido.toneladasPendientesAsignar();
		fila.porcentajePedidoCubierto =
		    pedido.toneladasSolicitadas <= 0.0001
		    ? 0
		    : 100.0 * alternativa.toneladas / pedido.toneladasSolicitadas;

		// generarAlternativas() agrega una alternativa de transferencia deposito-deposito cuyo
		// origen no es un nodo de la red: existe solo para dejar escrito que el modelo no la
		// mueve. Esa no tiene ciclo fisico que descomponer.
		if (modelo.datos.existeUbicacion(alternativa.idOrigen)) {

		    double[] etapas =
		        componentesCicloFisico(
		            pedido, alternativa.idOrigen, alternativa.circuito, alternativa.esCrossDock,
		            alternativa.toneladas);

		    double suma = 0;

		    for (int i = 0; i < etapas.length; i++) {
		        suma += etapas[i];
		    }

		    double total = modelo.horasCicloAlternativa(pedido, alternativa);

		    // C-13: el tiempo por etapa tiene que sumar el ciclo con el que se decidio.
		    if (Math.abs(suma - total) > 0.0001) {
		        modelo.error(
		            "C-13: las etapas de " + alternativa.clave() + " suman " + suma
		            + " y el ciclo del evaluador es " + total);
		    }

		    fila.horasFleteProducto = etapas[0];
		    fila.horasCargaEstiba = etapas[1];
		    fila.horasViajeVacio = etapas[2];
		    fila.horasViajeCargado = etapas[3];
		    fila.horasDescargaTerminal = etapas[4];
		    fila.horasConsolidacionTerminal = etapas[5];
		    fila.horasCicloFisicoTotal = total;
		}

		fila.diaEntregaEstimado = alternativa.diaEntregaEstimado;
		fila.holguraEstimadaDias = pedido.fechaLimiteTerminal - alternativa.diaEntregaEstimado;
		fila.llegaATiempoEstimado = alternativa.llegaATiempo;

		fila.costoFleteProducto = alternativa.costoFleteProducto;
		fila.costoRoundTrip = alternativa.costoRoundTrip;
		fila.costoEstiba = alternativa.costoEstiba;
		fila.costoOut = alternativa.costoOut;
		fila.costoThc = alternativa.costoTHC;
		fila.costoTerminal = alternativa.costoTerminal;
		fila.costoDespachante = alternativa.costoDespachante;
		fila.costoInHundido = alternativa.costoInHundido;
		fila.costoAlmacenajeHundido = alternativa.costoAlmacenajeHundido;
		fila.costoFleteHundido = alternativa.costoFleteHundido;
		fila.costoHistorico = alternativa.costoHistorico;
		fila.costoIncremental = alternativa.costoIncremental;
		fila.costoEndToEnd = alternativa.costoEndToEnd;
		fila.costoIncrementalUsdTn = alternativa.costoUnitarioSegun(false);
		fila.costoEndToEndUsdTn = alternativa.costoUnitarioSegun(true);
		fila.costoIncrementalUsdCont =
		    alternativa.contenedores <= 0
		    ? 0
		    : alternativa.costoIncremental / alternativa.contenedores;
		fila.costoUnitarioSinRestriccion = alternativa.costoUnitarioSinRestriccion;

		fila.factible = alternativa.factible;
		fila.codigoMotivo = alternativa.codigoMotivo;
		fila.detalleMotivo = alternativa.motivoNoFactible;
		fila.idAlternativa = alternativa.idAlternativa;

		return fila;
	}

	public void registrarDecisionRonda(Pedido pedido, String idDecision, int ronda, java.util.List<AlternativaCircuito> alternativas, java.util.List<AlternativaCircuito> ranking, AlternativaCircuito ejecutada, double tomadas, double saldoAntes) {
		// Una fila por alternativa de la ronda. La ronda es parte de la identidad porque
		// asignarConEvaluador() vuelve a generar las alternativas en cada vuelta: la misma
		// alternativa evaluada dos veces en el mismo dia son dos hechos distintos (ADR-055).
		//
		// El nivel RESUMIDA escribe solo la elegida: las descartadas son el grueso del volumen y
		// solo hacen falta para explicar por que no gano otra.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		decisionesAuditadas++;

		double costoElegida =
		    ejecutada == null ? 0 : ejecutada.costoUnitarioSegun(modelo.decideEndToEnd());

		for (AlternativaCircuito alternativa : alternativas) {

		    boolean elegida = alternativa == ejecutada;

		    String resultado =
		        elegida
		        ? RegistroDecisionAlternativa.ELEGIDA
		        : (AlternativaCircuito.NO_TOMADA_AL_EJECUTAR.equals(alternativa.codigoMotivo)
		            ? RegistroDecisionAlternativa.INTENTADA_FALLIDA
		            : (alternativa.factible
		                ? RegistroDecisionAlternativa.NO_INTENTADA
		                : RegistroDecisionAlternativa.NO_FACTIBLE));

		    if (!alternativa.codigoMotivo.isEmpty()) {

		        Long cantidad = motivosAuditoria.get(alternativa.codigoMotivo);

		        motivosAuditoria.put(
		            alternativa.codigoMotivo,
		            (cantidad == null ? 0L : cantidad.longValue()) + 1);
		    }

		    if (elegida) {
		        alternativasElegidasAuditadas++;
		    }

		    if (!elegida && !modelo.auditoria.registraDescartadas()) {
		        continue;
		    }

		    RegistroDecisionAlternativa fila = filaDecision(pedido, alternativa);

		    fila.idDecision = idDecision;
		    fila.ronda = ronda;
		    fila.ordenRanking = ranking.indexOf(alternativa) + 1;
		    fila.resultadoEjecucion = resultado;
		    fila.toneladasTomadas = elegida ? tomadas : 0;
		    fila.costoElegidaUsdTn = costoElegida;
		    fila.saldoPedidoAntes = saldoAntes;
		    fila.saldoPedidoDespues = pedido.toneladasPendientesAsignar();

		    double unitario = fila.costoIncrementalUsdTn;

		    if (modelo.decideEndToEnd()) {
		        unitario = fila.costoEndToEndUsdTn;
		    }

		    fila.diferenciaVsElegidaUsdTn =
		        ejecutada == null || Double.isInfinite(unitario) ? 0 : unitario - costoElegida;

		    // La alternativa mas barata que no se pudo usar es el precio de la restriccion: es el
		    // numero que explica cuanto cuesta la capacidad que falta (ADR-060).
		    fila.esMasBarataNoFactible =
		        !alternativa.factible
		        && ejecutada != null
		        && !Double.isInfinite(alternativa.costoUnitarioSinRestriccion)
		        && alternativa.costoUnitarioSinRestriccion < costoElegida - 0.0001;

		    if (fila.esMasBarataNoFactible) {
		        sobrecostoVsMasBarataAuditoria +=
		            (costoElegida - alternativa.costoUnitarioSinRestriccion) * tomadas;
		    }

		    modelo.auditoria.escribir(AuditoriaRed.DECISIONES, fila.toCsv());
		}
	}

	public void emitirArco(RegistroEjecucionArco arco) {
		// Una fila de ejecucion_arcos, con el agregado que alimenta la vista de lectura.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		arco.runId = modelo.auditoria.runId;
		arco.escenario = modelo.idEscenario;
		arco.replica = modelo.replica;
		arco.idEventoArco = ++secuenciaArcoAuditoria;

		double[] agregado = arcosAuditoria.get(arco.tipoArco);

		if (agregado == null) {
		    agregado = new double[4];
		    arcosAuditoria.put(arco.tipoArco, agregado);
		}

		agregado[0]++;
		agregado[1] += arco.toneladas;
		agregado[2] += arco.duracionRealHoras;
		agregado[3] += arco.duracionEsperadaHoras < 0 ? 0 : arco.duracionEsperadaHoras;

		modelo.auditoria.escribir(AuditoriaRed.ARCOS, arco.toCsv());
	}

	public String tipoArcoDeBloque(String bloque) {
		// Traduccion del bloque del flowchart al arco fisico que representa. Un bloque que no es un
		// movimiento ni una espera fisica no es un arco: el almacenaje y los cargos de deposito ya
		// viven en costos_eventos y duplicarlos aca haria que el costo por arco no reconcilie.
		if ("colaCamiones".equals(bloque)) {
		    return RegistroEjecucionArco.ESPERA_PORTACONTENEDOR;
		}

		if ("viajarVacioAlOrigen".equals(bloque)) {
		    return RegistroEjecucionArco.TERMINAL_ORIGEN_VACIO;
		}

		if ("cargarCamion".equals(bloque) || "cargarGranel".equals(bloque)) {
		    return RegistroEjecucionArco.CARGA_CONSOLIDACION;
		}

		if ("viajarPuerto".equals(bloque) || "viajarTerminalGranel".equals(bloque)) {
		    return RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO;
		}

		if ("descargarPuerto".equals(bloque) || "descargarTerminal".equals(bloque)) {
		    return RegistroEjecucionArco.DESCARGA_TERMINAL;
		}

		if ("consolidarCarga".equals(bloque)) {
		    return RegistroEjecucionArco.CONSOLIDACION_TERMINAL;
		}

		return "";
	}

	public void cerrarArcoEnvio(ContenedorExportacion envio) {
		// Cierra el arco en el que estaba el envio. Se cierra al salir y no al entrar porque recien
		// al salir existen la duracion real y el estado final; los campos de etapa que ADR-063 ya
		// puso para C-05 son los que dicen donde estaba y cuanto deberia haber durado.
		if (!modelo.auditoria.activa() || envio == null) {
		    return;
		}

		if (envio.bloqueActual == null || envio.bloqueActual.isEmpty() || envio.diaEntradaBloque < 0) {
		    return;
		}

		String tipo = tipoArcoDeBloque(envio.bloqueActual);

		if (tipo.isEmpty()) {
		    return;
		}

		RegistroEjecucionArco arco = new RegistroEjecucionArco();

		arco.tipoArco = tipo;
		arco.codigoPedido = envio.pedido == null ? "" : envio.pedido.codigoPedido;
		arco.idEnvio = envio.codigoEnvio;
		arco.idContenedor = envio.idContenedor;
		arco.idAsignacion = envio.idAsignacionPedido;

		AsignacionPedido asignacion = modelo.asignacionDeEnvio(envio);

		if (asignacion != null) {
		    arco.idDecision = asignacion.idDecision;
		    arco.idAlternativa = asignacion.idAlternativa;
		}

		arco.idLote =
		    envio.lote == null
		    ? ""
		    : "" + envio.lote.idLote;

		arco.producto = "" + envio.producto;
		arco.circuito = "" + envio.circuito;
		arco.esCrossDock = envio.esCrossDock;
		arco.toneladas = envio.toneladas;
		arco.contenedores = 1;
		arco.viajes = 1;

		String[] extremos = modelo.extremosArcoEnvio(envio, tipo);

		arco.origen = extremos[0];
		arco.destino = extremos[1];

		// La tabla Distancia declara un solo sentido por tramo (ADR-061): el arco del vacio va
		// terminal -> origen y su fila es la de la ida.
		arco.distanciaKm =
		    arco.origen.equals(arco.destino)
		    ? 0
		    : Math.max(0, modelo.datos.distanciaKmSimetrica(arco.origen, arco.destino));

		arco.diaProgramacion = envio.diaCreacion;
		arco.diaInicio = envio.diaEntradaBloque;
		arco.diaFin = modelo.time();
		arco.duracionRealHoras = Math.max(0, (modelo.time() - envio.diaEntradaBloque) * 24.0);
		arco.duracionEsperadaHoras = envio.horasEsperadasBloque;

		arco.recursoUtilizado =
		    RegistroEjecucionArco.CARGA_CONSOLIDACION.equals(tipo)
		        || RegistroEjecucionArco.CONSOLIDACION_TERMINAL.equals(tipo)
		    ? "POSICION_CONSOLIDACION"
		    : (envio.circuito == EstrategiaLogistica.CONSOLIDACION_TERMINAL
		        ? "FLOTA_PRODUCTO"
		        : "PORTACONTENEDOR");

		arco.idRecurso = envio.bloqueActual;
		arco.estadoFinal = "COMPLETADO";

		emitirArco(arco);
	}

	public void registrarArcoViajeProducto(ViajeProducto viaje) {
		// El viaje de producto es un arco: el producto sale del origen al salir el camion y entra al
		// destino al llegar (ADR-061). Se emite al llegar, cuando la duracion real existe. Un viaje
		// cancelado no genera arco: no hubo movimiento, y el motivo ya queda en la decision.
		if (!modelo.auditoria.activa() || viaje == null || viaje.ocupaSoloFlota) {
		    return;
		}

		RegistroEjecucionArco arco = new RegistroEjecucionArco();

		arco.tipoArco =
		    "PLANTA".equals(viaje.origen)
		    ? RegistroEjecucionArco.PLANTA_DEPOSITO
		    : RegistroEjecucionArco.DEPOSITO_DEPOSITO;

		if (viaje.crossDock) {
		    arco.tipoArco = RegistroEjecucionArco.CROSS_DOCK;
		}

		arco.codigoPedido = viaje.codigoPedido;
		arco.idLote = viaje.idLote > 0 ? "" + viaje.idLote : "";
		arco.producto = "" + viaje.producto;
		arco.circuito = "" + viaje.estrategia;
		arco.esCrossDock = viaje.crossDock;
		arco.origen = viaje.origen;
		arco.destino = viaje.destino;
		arco.toneladas = viaje.toneladas;
		arco.viajes = 1;
		arco.distanciaKm = viaje.distanciaKmIda;
		arco.diaProgramacion = viaje.diaProgramacion;
		arco.diaInicio = viaje.diaSalida;
		arco.diaFin = viaje.diaLlegadaDestino;
		arco.duracionRealHoras = Math.max(0, (viaje.diaLlegadaDestino - viaje.diaSalida) * 24.0);
		arco.duracionEsperadaHoras = viaje.duracionIdaDias * 24.0;
		arco.recursoUtilizado = "FLOTA_PRODUCTO";
		arco.idRecurso = "CAMION-" + viaje.idCamion;
		arco.estadoFinal = "COMPLETADO";
		arco.idAsignacion = viaje.idOperacion;

		emitirArco(arco);
	}

	public void registrarArcoEsperaPosicion(ContenedorExportacion contenedor, int diasEspera) {
		// La espera por una posicion de consolidacion es un arco de espera: sin ella la suma de las
		// etapas no reconstruye el tiempo del envio, y es una de las dos esperas que explican el
		// atraso (ADR-060).
		if (!modelo.auditoria.activa() || contenedor == null || diasEspera <= 0) {
		    return;
		}

		RegistroEjecucionArco arco = new RegistroEjecucionArco();

		arco.tipoArco = RegistroEjecucionArco.ESPERA_POSICION;
		arco.codigoPedido = contenedor.pedido == null ? "" : contenedor.pedido.codigoPedido;
		arco.idContenedor = contenedor.idContenedor;
		arco.idAsignacion = contenedor.idAsignacionPedido;
		arco.producto = "" + contenedor.producto;
		arco.circuito = "" + contenedor.circuito;
		arco.esCrossDock = contenedor.esCrossDock;
		arco.origen = contenedor.idUbicacionOperacion;
		arco.destino = contenedor.idUbicacionOperacion;
		arco.toneladas = contenedor.cantidadAsignadaTon;
		arco.contenedores = 1;
		arco.diaInicio = modelo.time() - diasEspera;
		arco.diaFin = modelo.time();
		arco.duracionRealHoras = diasEspera * 24.0;

		// Esperar una posicion no tiene techo fisico, igual que esperar un portacontenedor: la
		// duracion esperada negativa es "no aplica", no cero (ADR-063).
		arco.duracionEsperadaHoras = -1;
		arco.recursoUtilizado = contenedor.tipoRecursoOperacion;
		arco.idRecurso = contenedor.idUbicacionOperacion;
		arco.estadoFinal = "COMPLETADO";

		emitirArco(arco);
	}

	public void reconciliarAuditoriaRed() {
		// Reconciliaciones de la auditoria. Ninguna compara dos exportaciones entre si: comparan la
		// tabla contra el estado del modelo, que es la unica forma de que puedan fallar.
		if (!modelo.auditoria.activa()) {
		    return;
		}

		// C-06: toda asignacion viva tiene decision y alternativa. Una asignacion sin decision es
		// producto comprometido que nadie puede explicar.
		long sinDecision = 0;

		long asignaciones = 0;

		for (Pedido pedido : modelo.pedidos) {

		    for (AsignacionPedido asignacion : pedido.asignaciones) {

		        asignaciones++;

		        if (asignacion.idDecision.isEmpty() || asignacion.idAlternativa.isEmpty()) {
		            sinDecision++;
		        }
		    }
		}

		// La politica fija no evalua alternativas: sus asignaciones no tienen decision porque no
		// hubo eleccion, y ahi la falta de identidad es el dato correcto (ADR-054).
		if (sinDecision > 0 && modelo.usaEvaluador()) {
		    modelo.error(
		        "C-06: " + sinDecision + " de " + asignaciones + " asignaciones decididas por el"
		        + " evaluador no tienen decision de origen. La trazabilidad esta cortada.");
		}

		if (sinDecision > 0) {
		    modelo.traceln(
		        "Auditoria de red: " + sinDecision + " de " + asignaciones + " asignaciones sin"
		        + " decision (politica fija, sin eleccion de alternativa).");
		}

		if (modelo.auditoria.filasDe(AuditoriaRed.ASIGNACIONES) != asignaciones) {
		    modelo.error(
		        "C-07: asignaciones_elegidas tiene "
		        + modelo.auditoria.filasDe(AuditoriaRed.ASIGNACIONES)
		        + " filas y el modelo tiene " + asignaciones + " asignaciones.");
		}

		// C-09: el importe de costos_eventos es el total de la campania, no una parte.
		if (modelo.registro.guardarDetalle) {

		    double sumaEventos = 0;

		    for (RegistroCostos.Cargo cargo : modelo.registro.detalle()) {
		        sumaEventos += cargo.importe;
		    }

		    if (Math.abs(sumaEventos - modelo.registro.total()) > 0.01) {
		        modelo.error(
		            "C-09: costos_eventos suma " + sumaEventos + " y el registro de la campania"
		            + " dice " + modelo.registro.total());
		    }

		    if (modelo.auditoria.filasDe(AuditoriaRed.COSTOS) != modelo.registro.detalle().size()) {
		        modelo.error(
		            "C-09: costos_eventos tiene " + modelo.auditoria.filasDe(AuditoriaRed.COSTOS)
		            + " filas y el registro tiene " + modelo.registro.detalle().size() + " cargos.");
		    }
		}

		// C-10: todo envio entregado dejo la secuencia completa de sus arcos. Sin la ultima etapa
		// el tiempo del envio no se puede reconstruir sumando arcos.
		long arcosEsperados = 0;

		for (String tipo : arcosAuditoria.keySet()) {
		    arcosEsperados += (long) arcosAuditoria.get(tipo)[0];
		}

		if (arcosEsperados != modelo.auditoria.filasDe(AuditoriaRed.ARCOS)) {
		    modelo.error(
		        "C-10: el agregado de arcos cuenta " + arcosEsperados + " y la tabla tiene "
		        + modelo.auditoria.filasDe(AuditoriaRed.ARCOS) + " filas.");
		}

		if (descuadresInventarioAuditoria > 0) {
		    modelo.error(
		        "C-12: " + descuadresInventarioAuditoria + " balances diarios de inventario no"
		        + " cerraron.");
		}
	}

	public String encabezadoCapacidadRecursos() {
		// snapshot_capacidad_recursos de ADR-064 es la tabla de capacidad de ADR-060: la ocupacion
		// por (recurso, sitio, dia) ya vive en una sola agenda y duplicarla en otra tabla obligaria
		// a reconciliar dos calendarios que pueden diferir. El encabezado es una funcion para que el
		// esquema publicado y el csv no puedan divergir.
		return "run_id,escenario,replica,dia,tipo_recurso,ubicacion,capacidad_nominal,"
		    + "reservada,consumida,liberada,ocupada,libre,cola,fecha";
	}

	public void escribirEsquemaAuditoria() {
		// Esquema de las tablas de auditoria: archivo, columnas y clave primaria de cada una. Se
		// genera desde los mismos encabezados que escriben los csv, asi que no puede quedar viejo:
		// si alguien agrega una columna, aparece aca sin tocar nada (ADR-064).
		String[] tablas = {
		    AuditoriaRed.DECISIONES, AuditoriaRed.ASIGNACIONES, AuditoriaRed.ARCOS,
		    AuditoriaRed.COSTOS, AuditoriaRed.INVENTARIO, AuditoriaRed.CAPACIDAD,
		    AuditoriaRed.ACUMULADOS
		};

		String[] archivos = {
		    AuditoriaRed.DECISIONES + ".csv", AuditoriaRed.ASIGNACIONES + ".csv",
		    AuditoriaRed.ARCOS + ".csv", AuditoriaRed.COSTOS + ".csv",
		    AuditoriaRed.INVENTARIO + ".csv", "capacidad_por_dia.csv",
		    AuditoriaRed.ACUMULADOS + ".csv"
		};

		String[] encabezados = {
		    RegistroDecisionAlternativa.encabezadoCsv(), AsignacionPedido.encabezadoCsv(),
		    RegistroEjecucionArco.encabezadoCsv(), encabezadoCostosEventos(),
		    SnapshotInventario.encabezadoCsv(), encabezadoCapacidadRecursos(),
		    encabezadoAcumuladosSitio()
		};

		String[] claves = {
		    "run_id|id_alternativa", "run_id|id_asignacion", "run_id|id_evento_arco",
		    "run_id|id_costo", "run_id|dia|ubicacion|producto",
		    "run_id|dia|tipo_recurso|ubicacion",
		    "run_id|tipo_ubicacion|ubicacion|indicador"
		};

		java.io.PrintWriter salida = null;

		try {
		    salida =
		        new java.io.PrintWriter(modelo.auditoria.directorio + "/esquema_auditoria.json", "UTF-8");

		    salida.println("{");
		    salida.println("  \"version_esquema\": \"" + AuditoriaRed.VERSION_ESQUEMA + "\",");
		    salida.println("  \"tablas\": [");

		    for (int i = 0; i < tablas.length; i++) {

		        salida.println("    {");
		        salida.println("      \"tabla\": \"" + tablas[i] + "\",");
		        salida.println("      \"archivo\": \"" + archivos[i] + "\",");

		        salida.print("      \"clave\": [");

		        String[] partes = claves[i].split("\\|");

		        for (int k = 0; k < partes.length; k++) {
		            salida.print((k == 0 ? "" : ", ") + "\"" + partes[k] + "\"");
		        }

		        salida.println("],");

		        String[] columnas = encabezados[i].split(",");

		        salida.println("      \"columnas\": [");

		        for (int j = 0; j < columnas.length; j++) {
		            salida.println(
		                "        \"" + columnas[j] + "\"" + (j == columnas.length - 1 ? "" : ","));
		        }

		        salida.println("      ]");
		        salida.println("    }" + (i == tablas.length - 1 ? "" : ","));
		    }

		    salida.println("  ]");
		    salida.println("}");

		} catch (java.io.IOException e) {
		    modelo.traceln("No se pudo escribir el esquema de auditoria: " + e.getMessage());

		} finally {

		    if (salida != null) {
		        salida.close();
		    }
		}
	}

	public String resumenAuditoriaRed() {
		// Vista de lectura de la auditoria (ADR-064). Es un resumen, no un tablero con filtros: el
		// tablero se construye sobre los csv en otro proyecto, y PLE no exporta vistas.
		if (!modelo.auditoria.activa()) {
		    return "Auditoria de red: DESACTIVADA";
		}

		String texto =
		    "AUDITORIA DE RED · " + modelo.auditoria.nivel + " · run " + modelo.auditoria.runId
		    + "\n\nDECISIONES\n"
		    + "  rondas auditadas " + decisionesAuditadas
		    + " · alternativas elegidas " + alternativasElegidasAuditadas
		    + " · filas " + modelo.auditoria.filasDe(AuditoriaRed.DECISIONES)
		    + "\n  costo de la restriccion (mas barata no factible) USD "
		    + String.format("%,.0f", sobrecostoVsMasBarataAuditoria);

		texto += "\n\nMOTIVOS DE DESCARTE";

		for (String motivo : motivosAuditoria.keySet()) {
		    texto += "\n  " + motivo + " " + motivosAuditoria.get(motivo);
		}

		texto += "\n\nARCOS EJECUTADOS (real vs esperado, horas)";

		for (String tipo : arcosAuditoria.keySet()) {

		    double[] agregado = arcosAuditoria.get(tipo);

		    texto +=
		        "\n  " + tipo + " · " + (long) agregado[0] + " arcos · "
		        + String.format("%,.0f", agregado[1]) + " tn · "
		        + String.format("%,.1f", agregado[0] <= 0 ? 0 : agregado[2] / agregado[0]) + " h"
		        + " (esperado "
		        + String.format("%,.1f", agregado[0] <= 0 ? 0 : agregado[3] / agregado[0]) + " h)";
		}

		texto +=
		    "\n\nTABLAS\n  " + AuditoriaRed.INVENTARIO + " "
		    + modelo.auditoria.filasDe(AuditoriaRed.INVENTARIO)
		    + " filas · descuadres " + descuadresInventarioAuditoria
		    + "\n  " + AuditoriaRed.COSTOS + " " + modelo.auditoria.filasDe(AuditoriaRed.COSTOS) + " filas"
		    + "\n  " + AuditoriaRed.ARCOS + " " + modelo.auditoria.filasDe(AuditoriaRed.ARCOS) + " filas";

		return texto;
	}

	public void registrarEtapaEnvio(ContenedorExportacion envio, String bloque, double horasEsperadas) {
		// C-05: cada envio declara en que bloque del flujo esta y cuanto deberia durar. Una
		// espera de recurso no tiene techo (horasEsperadas < 0); un Delay si (ADR-063).
		if (envio == null) {
		    return;
		}

		// El arco anterior se cierra antes de declarar el nuevo: recien al salir del bloque
		// existen la duracion real y el estado final (ADR-064). Los tres campos que ADR-063 puso
		// para C-05 son los mismos que describen el arco, asi que no hay una segunda etapa que
		// pueda quedar desincronizada de la que vigila C-05.
		cerrarArcoEnvio(envio);

		// El tramo cargado hacia la terminal es el unico movimiento del envio que la vista dibuja:
		// el resto de los bloques son operaciones dentro de un sitio o el vacio de vuelta.
		if (
		    "viajarPuerto".equals(envio.bloqueActual)
		    || "viajarTerminalGranel".equals(envio.bloqueActual)
		) {
		    modelo.redVisual.registrarFlujoVisual(
		        envio.idSitioOrigen,
		        envio.pedido == null ? "" : envio.pedido.puertoSalida.idUbicacion,
		        envio.producto,
		        envio.toneladas);
		}

		envio.bloqueActual = bloque;
		envio.diaEntradaBloque = modelo.time();
		envio.horasEsperadasBloque = horasEsperadas;
	}
}
