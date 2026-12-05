// ARCHIVO GENERADO POR tools/exportar_modelo.py — NO EDITAR A MANO.
// Espejo legible del modelo AnyLogic. La fuente de verdad es el .alp.

/**
 * Vista de red en vivo (ADR-072, ADR-073): dibuja nodos, tramos y figuras en movimiento sobre
 * la presentacion de Main. Es presentacion pura: lee el estado del modelo y no decide nada.
 * Con animacionRed = false no crea figuras (ADR-078).
 */
public class VistaRed implements java.io.Serializable {

	private static final long serialVersionUID = 1L;

	private final Main modelo;

	public java.util.LinkedHashMap<String, double[]> posicionRedVisual = new java.util.LinkedHashMap<String, double[]>();
	public java.util.LinkedHashMap<String, com.anylogic.engine.markup.GISRoute> arcoRedVisual = new java.util.LinkedHashMap<String, com.anylogic.engine.markup.GISRoute>();
	public java.util.HashMap<String, String> rutaDesdeRedVisual = new java.util.HashMap<String, String>();
	public int tramosPorCalleRedVisual = 0;
	public double diferenciaRutaMaximaRedVisual = 0;
	public String tramoDiferenciaMaximaRedVisual = "";
	public int tramosDistintosRedVisual = 0;
	public java.util.LinkedHashMap<String, double[]> flujoRedVisual = new java.util.LinkedHashMap<String, double[]>();
	// Filtros de V4: solo cambian que se dibuja. -1 = todos los productos.
	public int filtroProductoRedVisual = -1;
	public boolean flujoDiaRedVisual = false;
	public boolean soloSitiosRojosRedVisual = false;
	public java.util.HashMap<String, double[]> flujoCierreAnteriorRedVisual = new java.util.HashMap<String, double[]>();
	public java.util.HashMap<String, double[]> flujoUltimoDiaRedVisual = new java.util.HashMap<String, double[]>();
	public int diaFlujoRedVisual = -1;
	public com.anylogic.engine.presentation.ShapeText cabeceraRedVisual = null;
	public com.anylogic.engine.presentation.ShapeText rotuloRedVisual = null;
	public com.anylogic.engine.presentation.ShapeText resumenRedVisual = null;
	public java.util.ArrayList<FiguraMapa> figurasRedVisual = new java.util.ArrayList<FiguraMapa>();
	public com.anylogic.engine.presentation.ShapeText estadoRedVisual = null;
	public int figurasRedVisualPico = 0;
	// Tope de contenedores dibujados por sitio: 4 filas de 12 debajo de la ficha.
	public int maximoContenedoresSitioRedVisual = 48;
	public boolean redVisualDibujada = false;
	public String sitioFichaRedVisual = null;
	public java.util.HashMap<String, java.util.ArrayDeque<double[]>> historialRedVisual = new java.util.HashMap<String, java.util.ArrayDeque<double[]>>();
	public com.anylogic.engine.presentation.ShapeRectangle fondoFichaRedVisual = null;
	public com.anylogic.engine.presentation.ShapeText textoFichaRedVisual = null;
	public com.anylogic.engine.presentation.ShapeText pieFichaRedVisual = null;
	public java.util.ArrayList<com.anylogic.engine.presentation.ShapeText> columnasFichaRedVisual = new java.util.ArrayList<com.anylogic.engine.presentation.ShapeText>();
	public java.util.ArrayList<com.anylogic.engine.presentation.ShapeRectangle> barrasFichaRedVisual = new java.util.ArrayList<com.anylogic.engine.presentation.ShapeRectangle>();
	public boolean redVisualGeografica = false;
	public java.util.ArrayList<String> sitiosSinCoordenadasRedVisual = new java.util.ArrayList<String>();

	public VistaRed(Main modelo) {
		this.modelo = modelo;
	}

	public java.util.LinkedHashSet<String> sitiosOrigenRedVisual = new java.util.LinkedHashSet<String>();
	public boolean origenAgrupadoRedVisual = true;
	public String claveTramoVisual(String origen, String destino) {
		// El tramo dibujado es la infraestructura, no el sentido del viaje: la tabla Distancia
		// declara un solo sentido (ADR-061) y los dos usan la misma linea.
		return origen.compareTo(destino) <= 0 ? origen + "|" + destino : destino + "|" + origen;
	}

	public void registrarFlujoVisual(String origen, String destino, TipoProducto producto, double toneladas) {
		// Acumulador de presentacion (ADR-072): da el grosor del arco. No es una fuente de verdad
		// del movimiento fisico -esa es ejecucion_arcos- y con la animacion apagada no se llena.
		if (!modelo.animacionRed || origen == null || destino == null || origen.equals(destino) || toneladas <= 0) {
		    return;
		}

		String clave = claveTramoVisual(origen, destino);
		double[] acumulado = flujoRedVisual.get(clave);

		if (acumulado == null) {
		    acumulado = new double[2 + TipoProducto.values().length];
		    flujoRedVisual.put(clave, acumulado);
		}

		// [0] toneladas, [1] movimientos, [2 + producto] toneladas de ese producto.
		acumulado[0] += toneladas;
		acumulado[1]++;
		if (producto != null) {
		    acumulado[2 + producto.ordinal()] += toneladas;
		}
	}

	public boolean productoVisible(TipoProducto producto) {
		return filtroProductoRedVisual < 0 || (producto != null && producto.ordinal() == filtroProductoRedVisual);
	}

	public double capacidadFiltradaRedVisual(String idUbicacion) {
		// Capacidad del sitio para el producto del filtro (o la suma, sin filtro).
		double total = 0;

		for (TipoProducto producto : TipoProducto.values()) {
		    if (productoVisible(producto)) {
		        total += capacidadProductoRedVisual(idUbicacion, producto);
		    }
		}

		return total;
	}

	public double stockFiltradoRedVisual(String idUbicacion) {
		double total = 0;

		for (TipoProducto producto : TipoProducto.values()) {
		    if (productoVisible(producto)) {
		        total += modelo.inventario.stock(idUbicacion, producto);
		    }
		}

		return total;
	}

	public boolean sitioEnRojo(String idUbicacion) {
		// Mismo umbral que el semaforo: rojo desde 90 % de ocupacion. Sin capacidad no hay rojo.
		double capacidad = capacidadFiltradaRedVisual(idUbicacion);
		return capacidad > 0 && 100.0 * stockFiltradoRedVisual(idUbicacion) / capacidad >= 90;
	}

	public boolean sitioFiltrado(String idUbicacion) {
		return soloSitiosRojosRedVisual && !sitioEnRojo(idUbicacion);
	}

	public boolean grupoOrigenVisible() {
		if (!origenAgrupado()) {
		    return false;
		}

		if (!soloSitiosRojosRedVisual) {
		    return true;
		}

		double capacidad = 0;
		double stock = 0;

		for (String id : sitiosOrigenRedVisual) {
		    capacidad += capacidadFiltradaRedVisual(id);
		    stock += stockFiltradoRedVisual(id);
		}

		return capacidad > 0 && 100.0 * stock / capacidad >= 90;
	}

	public void filtrarProducto(int indice) {
		filtroProductoRedVisual = indice;
		aplicarFiltrosRedVisual();
	}

	public void verFlujoDia(boolean dia) {
		flujoDiaRedVisual = dia;
		aplicarFiltrosRedVisual();
	}

	public void alternarSoloRojos() {
		soloSitiosRojosRedVisual = !soloSitiosRojosRedVisual;
		aplicarFiltrosRedVisual();
	}

	public void aplicarFiltrosRedVisual() {
		// Los botones redibujan al instante, sin esperar el cierre del dia. Solo presentacion.
		if (!modelo.animacionRed || !redVisualDibujada) {
		    return;
		}

		refrescarArcosRedVisual();
		escribirCabeceraRedVisual();
		moverFigurasRedVisual();
	}

	public double toneladasFlujoFiltro(double[] flujo) {
		if (flujo == null) {
		    return 0;
		}

		return filtroProductoRedVisual < 0 ? flujo[0] : flujo[2 + filtroProductoRedVisual];
	}

	public void cerrarDiaFlujoRedVisual() {
		// Flujo del ultimo dia cerrado: acumulado de hoy menos el del cierre anterior. Se calcula
		// una vez por dia, aunque la vista se refresque mas de una vez en el mismo dia.
		int dia = modelo.diaCampania();

		if (dia == diaFlujoRedVisual) {
		    return;
		}

		diaFlujoRedVisual = dia;
		flujoUltimoDiaRedVisual.clear();

		for (String clave : flujoRedVisual.keySet()) {
		    double[] hoy = flujoRedVisual.get(clave);
		    double[] antes = flujoCierreAnteriorRedVisual.get(clave);
		    double[] delta = new double[hoy.length];

		    for (int i = 0; i < hoy.length; i++) {
		        delta[i] = hoy[i] - (antes == null ? 0 : antes[i]);
		    }

		    flujoUltimoDiaRedVisual.put(clave, delta);
		    flujoCierreAnteriorRedVisual.put(clave, hoy.clone());
		}
	}

	public void refrescarArcosRedVisual() {
		// Grosor = toneladas del producto filtrado, del ultimo dia o acumuladas en la campania.
		java.util.Map<String, double[]> fuente = flujoDiaRedVisual ? flujoUltimoDiaRedVisual : flujoRedVisual;

		double toneladasMaximas = 0;

		for (double[] flujo : fuente.values()) {
		    toneladasMaximas = Math.max(toneladasMaximas, toneladasFlujoFiltro(flujo));
		}

		for (String clave : arcoRedVisual.keySet()) {

		    com.anylogic.engine.markup.GISRoute arco = arcoRedVisual.get(clave);
		    double toneladas = toneladasFlujoFiltro(fuente.get(clave));

		    // Con un filtro activo, el tramo sin flujo se oculta: varios tramos comparten la misma
		    // ruta y la linea del que no tiene flujo cortaba a tramos la del que si tiene.
		    boolean sinFlujo = toneladas <= 0 || toneladasMaximas <= 0;
		    arco.setVisible(!sinFlujo || (filtroProductoRedVisual < 0 && !flujoDiaRedVisual));

		    if (sinFlujo) {
		        arco.setLineWidth(1);
		        arco.setLineColor(new java.awt.Color(148, 163, 184));
		        continue;
		    }

		    arco.setLineWidth(1 + 7 * Math.sqrt(toneladas / toneladasMaximas));
		    arco.setLineColor(flujoDiaRedVisual ? new java.awt.Color(13, 148, 136) : new java.awt.Color(37, 99, 235));
		}
	}

	public String nombreFiltroProducto() {
		return filtroProductoRedVisual < 0 ? "todos" : TipoProducto.values()[filtroProductoRedVisual].name().toLowerCase();
	}

	public void escribirCabeceraRedVisual() {
		// KPIs de cabecera, los mismos del tablero, y el estado de los filtros.
		if (cabeceraRedVisual == null) {
		    return;
		}

		cabeceraRedVisual.setText(
		    "Exportadas " + numeroFicha(modelo.toneladasExportadas()) + " tn"
		    + "  ·  servicio " + Math.round(100 * modelo.nivelServicio()) + " %"
		    + "  ·  entregados " + modelo.contarPedidos(EstadoPedido.ENTREGADO)
		    + "  ·  atrasados " + modelo.contarPedidos(EstadoPedido.ATRASADO)
		    + "  ·  caja " + numeroFicha(modelo.costoTotalCampania()) + " USD"
		    + "\nFiltro: producto " + nombreFiltroProducto()
		    + "  ·  arcos " + (flujoDiaRedVisual ? "flujo del ultimo dia" : "acumulado de la campania")
		    + "  ·  sitios " + (soloSitiosRojosRedVisual ? "solo en rojo (>= 90 %)" : "todos"));
	}

	public double capacidadNodoRedVisual(String idUbicacion) {
		// Capacidad de almacenamiento declarada del nodo, sumada sobre los productos. La terminal no
		// almacena: devuelve 0 y el nodo se dibuja sin semaforo de ocupacion.
		double total = 0;

		for (TipoProducto producto : TipoProducto.values()) {
		    total +=
		        "PLANTA".equals(idUbicacion)
		        ? modelo.planta.getCapacidad(producto)
		        : modelo.datos.capacidadDeclaradaTn(idUbicacion, producto, modelo.diaCampania());
		}

		return total;
	}

	public double stockNodoRedVisual(String idUbicacion) {
		double total = 0;

		for (TipoProducto producto : TipoProducto.values()) {
		    total += modelo.inventario.stock(idUbicacion, producto);
		}

		return total;
	}

	public java.awt.Color colorOcupacionRedVisual(double ocupacionPct) {
		// Semaforo de ocupacion del nodo. Sin capacidad declarada no hay semaforo: gris.
		if (ocupacionPct < 0) {
		    return new java.awt.Color(148, 163, 184);
		}

		if (ocupacionPct < 70) {
		    return new java.awt.Color(34, 150, 83);
		}

		if (ocupacionPct < 90) {
		    return new java.awt.Color(235, 160, 20);
		}

		return new java.awt.Color(200, 50, 50);
	}

	public java.awt.Color colorTipoNodoRedVisual(String tipo) {
		if ("PLANTA".equals(tipo)) {
		    return new java.awt.Color(30, 58, 138);
		}

		return "TERMINAL".equals(tipo)
		    ? new java.awt.Color(109, 40, 217)
		    : new java.awt.Color(100, 116, 139);
	}

	public String listaSitiosSinCoordenadasRedVisual() {
		StringBuilder lista = new StringBuilder();

		for (int i = 0; i < sitiosSinCoordenadasRedVisual.size(); i++) {
		    lista.append(i == 0 ? "" : i % 5 == 0 ? ",\n   " : ", ");
		    lista.append(sitiosSinCoordenadasRedVisual.get(i));
		}

		return lista.toString();
	}

	public void calcularPosicionesRedVisual() {
		// Posicion de cada sitio en el mapa GIS (ADR-079): latitud y longitud de la tabla Ubicacion.
		// Un sitio sin coordenadas no se dibuja. Las coordenadas no entran en ninguna decision: el
		// tiempo y el costo del tramo siguen saliendo de la tabla Distancia.
		posicionRedVisual.clear();
		sitiosOrigenRedVisual.clear();
		sitiosSinCoordenadasRedVisual.clear();
		redVisualGeografica = true;

		DatosEntrada.Ubicacion planta = null;

		for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		    if (!u.tieneCoordenadas()) {
		        redVisualGeografica = false;
		        sitiosSinCoordenadasRedVisual.add(u.idUbicacion);
		        continue;
		    }

		    posicionRedVisual.put(u.idUbicacion, new double[] {u.latitud, u.longitud});

		    if ("PLANTA".equals(u.tipo)) {
		        planta = u;
		    }
		}

		// Zona de origen: los sitios a menos de 150 km de la planta. Es el grupo que en la vista
		// completa se dibuja como un solo simbolo, porque sus sitios quedan uno encima del otro.
		if (planta != null) {
		    for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		        if (u.tieneCoordenadas() && distanciaKmRedVisual(planta.latitud, planta.longitud, u.latitud, u.longitud) < 150) {
		            sitiosOrigenRedVisual.add(u.idUbicacion);
		        }
		    }
		}
	}

	public double distanciaKmRedVisual(double lat1, double lon1, double lat2, double lon2) {
		double dLat = Math.toRadians(lat2 - lat1);
		double dLon = Math.toRadians(lon2 - lon1);
		double a =
		    Math.sin(dLat / 2) * Math.sin(dLat / 2)
		    + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
		return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
	}

	public void ubicarSitiosRedVisual() {
		// Cada sitio es un agente en el espacio GIS de Main y se dibuja a si mismo en su lugar real:
		// una fila nueva en Ubicacion aparece en el mapa sin tocar la presentacion.
		double[] p = posicionRedVisual.get("PLANTA");

		if (p != null) {
		    modelo.planta.setLatLon(p[0], p[1]);
		}

		for (Deposito d : modelo.depositos) {
		    p = posicionRedVisual.get(d.idUbicacion);
		    if (p != null) {
		        d.setLatLon(p[0], p[1]);
		    }
		}

		for (Terminal t : modelo.terminales) {
		    p = posicionRedVisual.get(t.idUbicacion);
		    if (p != null) {
		        t.setLatLon(p[0], p[1]);
		    }
		}
	}

	public void encuadrar(String zona) {
		// Botones de encuadre: red completa, zona de origen o puertos (el resto de los sitios).
		double latMin = Double.MAX_VALUE;
		double latMax = -Double.MAX_VALUE;
		double lonMin = Double.MAX_VALUE;
		double lonMax = -Double.MAX_VALUE;

		for (String id : posicionRedVisual.keySet()) {
		    boolean origen = sitiosOrigenRedVisual.contains(id);

		    if (("ORIGEN".equals(zona) && !origen) || ("PUERTOS".equals(zona) && origen)) {
		        continue;
		    }

		    double[] p = posicionRedVisual.get(id);
		    latMin = Math.min(latMin, p[0]);
		    latMax = Math.max(latMax, p[0]);
		    lonMin = Math.min(lonMin, p[1]);
		    lonMax = Math.max(lonMax, p[1]);
		}

		if (latMin > latMax) {
		    return;
		}

		double margenLat = Math.max(0.05, (latMax - latMin) * 0.5);
		double margenLon = Math.max(0.05, (lonMax - lonMin) * 0.5);

		// A la derecha queda lugar para la ficha de cada sitio, que se dibuja a la derecha del punto.
		origenAgrupadoRedVisual = "RED".equals(zona);
		modelo.mapaRed.fitBounds(latMin - margenLat, lonMin - margenLon, latMax + margenLat, lonMax + margenLon + (lonMax - lonMin) * 0.3);
	}

	public boolean origenAgrupado() {
		// En el encuadre Red completa los sitios de origen quedan uno encima del otro: se dibujan
		// como un solo simbolo y los demas sitios muestran solo icono y nombre.
		return modelo.animacionRed && origenAgrupadoRedVisual;
	}

	public boolean sitioCompleto(String idUbicacion) {
		return !origenAgrupado() && !sitioFiltrado(idUbicacion);
	}

	public boolean sitioOculto(String idUbicacion) {
		return (origenAgrupado() && sitiosOrigenRedVisual.contains(idUbicacion)) || sitioFiltrado(idUbicacion);
	}

	public double capacidadProductoRedVisual(String idUbicacion, TipoProducto producto) {
		return "PLANTA".equals(idUbicacion)
		    ? modelo.planta.getCapacidad(producto)
		    : modelo.datos.capacidadDeclaradaTn(idUbicacion, producto, modelo.diaCampania());
	}

	public double anchoBarra(String idUbicacion, TipoProducto producto, double ancho) {
		// Barra de ocupacion por producto: stock sobre capacidad declarada. La terminal no almacena.
		double capacidad = capacidadProductoRedVisual(idUbicacion, producto);

		if (capacidad <= 0 || !productoVisible(producto)) {
		    return 0;
		}

		return ancho * Math.max(0, Math.min(1, modelo.inventario.stock(idUbicacion, producto) / capacidad));
	}

	public java.awt.Color colorSitio(String idUbicacion) {
		double capacidad = capacidadFiltradaRedVisual(idUbicacion);

		if (capacidad <= 0) {
		    DatosEntrada.Ubicacion u = modelo.datos.ubicacion(idUbicacion);
		    return colorTipoNodoRedVisual(u == null ? "" : u.tipo);
		}

		return colorOcupacionRedVisual(100.0 * stockFiltradoRedVisual(idUbicacion) / capacidad);
	}

	public String textoOcupacionSitio(String idUbicacion) {
		double capacidad = capacidadFiltradaRedVisual(idUbicacion);
		return capacidad <= 0 ? "" : Math.round(100.0 * stockFiltradoRedVisual(idUbicacion) / capacidad) + " %";
	}

	public String textoDetalleSitio(String idUbicacion) {
		double capacidad = capacidadFiltradaRedVisual(idUbicacion);
		double stock = stockFiltradoRedVisual(idUbicacion);
		String texto = capacidad > 0 ? Math.round(stock) + " / " + Math.round(capacidad) + " tn" : Math.round(stock) + " tn";
		return texto + "\n" + textoConsolidacionSitio(idUbicacion);
	}

	public String textoConsolidacionSitio(String idUbicacion) {
		// Contenedores armados en el sitio, acumulados en la campania (los mismos de acumulados_sitio).
		if ("PLANTA".equals(idUbicacion)) {
		    return "consolidados " + modelo.planta.contenedoresConsolidados + " cont.";
		}

		for (Deposito d : modelo.depositos) {
		    if (idUbicacion.equals(d.idUbicacion)) {
		        return "consolidados " + d.contenedoresConsolidados + " · cross dock " + d.contenedoresCrossDock + " cont.";
		    }
		}

		for (Terminal t : modelo.terminales) {
		    if (idUbicacion.equals(t.idUbicacion)) {
		        return "consolidados " + Math.round(t.toneladasConsolidadas) + " tn";
		    }
		}

		return "";
	}

	public java.awt.Color colorGrupoOrigen() {
		double capacidad = 0;
		double stock = 0;

		for (String id : sitiosOrigenRedVisual) {
		    capacidad += capacidadFiltradaRedVisual(id);
		    stock += stockFiltradoRedVisual(id);
		}

		return colorOcupacionRedVisual(capacidad <= 0 ? -1 : 100.0 * stock / capacidad);
	}

	public String textoGrupoOrigen() {
		double capacidad = 0;
		double stock = 0;

		for (String id : sitiosOrigenRedVisual) {
		    capacidad += capacidadFiltradaRedVisual(id);
		    stock += stockFiltradoRedVisual(id);
		}

		return "Origen · " + sitiosOrigenRedVisual.size() + " sitios"
		    + "\n" + Math.round(stock) + " / " + Math.round(capacidad) + " tn"
		    + "\nuse el boton Tucuman";
	}

	public void dibujarRedVisual() {
		// Vista de red (ADR-072). Capa de presentacion: lee estado ya calculado y no escribe nada del
		// modelo. Con animacionRed = false no se crea ninguna figura y la corrida decide igual.
		if (!modelo.animacionRed || redVisualDibujada) {
		    return;
		}

		redVisualDibujada = true;

		calcularPosicionesRedVisual();

		ubicarSitiosRedVisual();

		// Arcos por calle (ADR-080): la ruta del servicio de AnyLogic solo se dibuja. Tiempos y
		// costos siguen saliendo de la tabla Distancia; si no hay ruta, el arco queda recto.
		for (DatosEntrada.Distancia d : modelo.datos.distancias) {

		    String clave = claveTramoVisual(d.origen, d.destino);

		    if (arcoRedVisual.containsKey(clave)) {
		        continue;
		    }

		    double[] desde = posicionRedVisual.get(d.origen);
		    double[] hasta = posicionRedVisual.get(d.destino);

		    if (desde == null || hasta == null) {
		        continue;
		    }

		    com.anylogic.engine.markup.GISRoute arco = rutaTramoRedVisual(desde, hasta);
		    rutaDesdeRedVisual.put(clave, d.origen);

		    if (arco.getSegmentCount() > 1 && d.distanciaKm > 0) {
		        double diferencia = Math.abs(arco.length(com.anylogic.engine.LengthUnits.KILOMETER) - d.distanciaKm) / d.distanciaKm;
		        if (diferencia > 0.2) {
		            tramosDistintosRedVisual++;
		        }
		        if (diferencia > diferenciaRutaMaximaRedVisual) {
		            diferenciaRutaMaximaRedVisual = diferencia;
		            tramoDiferenciaMaximaRedVisual = d.origen + "-" + d.destino;
		        }
		    }

		    arco.setLineColor(new java.awt.Color(148, 163, 184));
		    arco.setLineWidth(1);
		    arcoRedVisual.put(clave, arco);
		}

		encuadrar("RED");

		dibujarLeyendaRedVisual();
		crearFichaRedVisual();
		actualizarRedVisual();

		// La serie de la ficha es de cierres de dia: el stock de apertura no entra.
		historialRedVisual.clear();
	}

	public com.anylogic.engine.markup.GISRoute rutaTramoRedVisual(double[] desde, double[] hasta) {
		// Ruta por calle solo para dibujar (ADR-080). Se pide una vez por tramo al armar la vista;
		// sin internet o sin ruta queda la linea recta y la corrida no cambia.
		try {
		    com.anylogic.engine.markup.GISRoute ruta = modelo.mapaRed.getRoute(desde[0], desde[1], hasta[0], hasta[1]);
		    if (ruta != null && ruta.getSegmentCount() > 1) {
		        tramosPorCalleRedVisual++;
		        return ruta;
		    }
		} catch (Exception e) {
		    // Servicio de rutas no disponible: se dibuja recto.
		}
		return new com.anylogic.engine.markup.GISRoute(
		    modelo.mapaRed, false,
		    new com.anylogic.engine.markup.GISMarkupSegmentLine(desde[0], desde[1], hasta[0], hasta[1]));
	}

	public void dibujarLeyendaRedVisual() {
		// Titulo, identidad de la corrida y leyenda. La identidad va en pantalla para que una captura
		// del mapa se pueda reproducir: sin escenario, replica y run_id, no se sabe que se esta viendo.
		com.anylogic.engine.presentation.ShapeText titulo =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 1960, -880, 0, new java.awt.Color(30, 58, 95),
		        "Red logistica de exportacion", new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16),
		        com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		titulo.setX(1960);
		titulo.setY(-880);
		modelo.presentation.add(titulo);

		rotuloRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 1960, -858, 0, new java.awt.Color(71, 85, 105),
		        "", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		rotuloRedVisual.setX(1960);
		rotuloRedVisual.setY(-858);
		modelo.presentation.add(rotuloRedVisual);

		cabeceraRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -880, 0, new java.awt.Color(30, 58, 95),
		        "", new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		cabeceraRedVisual.setX(2700);
		cabeceraRedVisual.setY(-880);
		modelo.presentation.add(cabeceraRedVisual);

		com.anylogic.engine.presentation.ShapeText leyenda =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -800, 0, new java.awt.Color(71, 85, 105),
		        "Sitio: punto con color de ocupacion (stock sobre capacidad declarada)"
		        + "\n   verde < 70%   ambar 70-90%   rojo > 90%   gris sin capacidad declarada"
		        + "\nBorde: azul planta, gris deposito, violeta terminal"
		        + "\nBarras: jugo (naranja), cascara (verde), aceite (amarillo) sobre su capacidad"
		        + "\nArco: grosor = toneladas movidas (azul acumulado, verde ultimo dia); ruta por calle solo para dibujar"
		        + "\nCuadrado: un contenedor, relleno por producto; en un sitio se apila debajo de su ficha"
		        + "\n   borde rojo esperando portacontenedor   ambar cargando   negro viajando   violeta en terminal"
		        + "\nCirculo sobre el arco: gris portacontenedor vacio al origen"
		        + "\n   naranja camion de producto cargado   naranja claro camion de regreso"
		        + "\nFiltros: producto, flujo del dia o acumulado y solo sitios en rojo; no cambian la corrida"
		        + "\n"
		        + (redVisualGeografica
		            ? "\nMapa GIS: cada sitio en su lugar real. La distancia que se costea es la de la tabla.\nRed completa agrupa los sitios de origen; use Tucuman o Puertos para ver cada sitio."
		              + "\nTramos por calle: " + tramosPorCalleRedVisual + " de " + arcoRedVisual.size() + " (el resto, recto)"
		              + (tramosPorCalleRedVisual > 0
		                  ? "\nRuta vs tabla Distancia: " + tramosDistintosRedVisual + " tramos difieren mas de 20 %; mayor " + Math.round(diferenciaRutaMaximaRedVisual * 100) + " % (" + tramoDiferenciaMaximaRedVisual + ")"
		                  : "")
		            : "\nSin latitud y longitud en Ubicacion (no se dibujan ni tienen ruta):\n   " + listaSitiosSinCoordenadasRedVisual()
		              + "\n   Complete latitud y longitud de esas filas en la hoja Ubicacion (si las columnas no existen, agreguelas una sola vez)."),
		        new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		leyenda.setX(2700);
		leyenda.setY(-800);
		modelo.presentation.add(leyenda);

		resumenRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -596, 0, new java.awt.Color(30, 41, 59),
		        "", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		resumenRedVisual.setX(2700);
		resumenRedVisual.setY(-596);
		modelo.presentation.add(resumenRedVisual);

		// Panel "ahora mismo" (ADR-073). Estado instantaneo del flujo, que es lo que ningun CSV puede
		// dar: el bug de los envios congelados de ADR-063 se lee aca sin abrir una tabla.
		estadoRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -496, 0, new java.awt.Color(30, 41, 59),
		        "", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		estadoRedVisual.setX(2700);
		estadoRedVisual.setY(-496);
		modelo.presentation.add(estadoRedVisual);
	}

	public void actualizarRedVisual() {
		// Refresco diario de la vista. Solo cambia color, grosor y texto de figuras que ya existen:
		// no crea objetos por evento, que es lo que haria caer el rendimiento en una campania larga.
		if (!modelo.animacionRed || !redVisualDibujada) {
		    return;
		}

		cerrarDiaFlujoRedVisual();
		refrescarArcosRedVisual();
		escribirCabeceraRedVisual();

		registrarHistorialRedVisual();

		// Al terminar la campania el reloj marca el instante de cierre, un dia despues del ultimo dia con
		// agenda: el rotulo muestra el ultimo dia de campania y no un "dia 365 de 364" que no existe.
		int diaRotulo = Math.min(modelo.diaCampania(), modelo.datos.escenario.duracionCampaniaDias);

		rotuloRedVisual.setText(
		    "dia " + diaRotulo + " de " + modelo.datos.escenario.duracionCampaniaDias
		    + (AuditoriaRed.fecha(diaRotulo).isEmpty()
		        ? "" : "  ·  " + AuditoriaRed.fecha(diaRotulo))
		    + "  ·  escenario " + modelo.idEscenario + "  ·  replica " + modelo.replica
		    + "  ·  run " + modelo.auditoria.runId);

		resumenRedVisual.setText(textoTramosRedVisual());

		// El panel instantaneo se refresca tambien al cierre del dia: asi la parte de C-05 que
		// publica -envios en curso y retenidos por bloque- se ve recien calculada y no con el
		// valor del dia anterior.
		moverFigurasRedVisual();
	}

	public FiguraMapa figuraRedVisual(int indice) {
		// Pool de figuras: agentes FiguraMapa que se crean una vez y se reusan viaje tras viaje.
		// Son presentacion pura: no tienen comportamiento ni entran en ninguna decision.
		while (figurasRedVisual.size() <= indice) {
		    FiguraMapa figura = modelo.add_figurasMapa();
		    figura.radioFigura = 0;
		    figurasRedVisual.add(figura);
		}

		return figurasRedVisual.get(indice);
	}

	public double[] posicionTramoRedVisual(String origen, String destino, double progreso) {
		// Avance sobre el arco dibujado (por calle o recto). El avance sale del reloj del motor y de
		// la duracion que el modelo ya fijo para ese bloque: lo que se dibuja no tiene una velocidad
		// propia ni usa el largo de la ruta.
		double[] desde = posicionRedVisual.get(origen);
		double[] hasta = posicionRedVisual.get(destino);

		if (desde == null || hasta == null || origen.equals(destino)) {
		    return null;
		}

		double avance = Math.max(0, Math.min(1, progreso));

		double dx = hasta[0] - desde[0];
		double dy = hasta[1] - desde[1];
		double largo = Math.sqrt(dx * dx + dy * dy);

		// Corrimiento perpendicular al tramo: la ida y la vuelta comparten la linea -la tabla
		// Distancia declara un solo sentido- y sin separarlas las figuras se pisan y no se ve
		// para donde va cada una. El signo lo da el sentido del viaje, no un sorteo.
		double desvioX = largo <= 0 ? 0 : -dy / largo * 7;
		double desvioY = largo <= 0 ? 0 : dx / largo * 7;

		// En el mapa la posicion es latitud y longitud: el corrimiento es una fraccion del tramo.
		double lat = desde[0] + dx * avance;
		double lon = desde[1] + dy * avance;

		String clave = claveTramoVisual(origen, destino);
		com.anylogic.engine.markup.GISRoute arco = arcoRedVisual.get(clave);
		if (arco != null && arco.getSegmentCount() > 1) {
		    double largoRuta = arco.length();
		    double fraccion = origen.equals(rutaDesdeRedVisual.get(clave)) ? avance : 1 - avance;
		    com.anylogic.engine.Position punto = arco.getPositionAtOffset(fraccion * largoRuta, new com.anylogic.engine.Position());
		    lat = punto.getLatitude();
		    lon = punto.getLongitude();
		}

		return new double[] {lat + desvioX * largo * 0.002, lon + desvioY * largo * 0.002};
	}

	public boolean ubicarFiguraRedVisual(int indice, String origen, String destino, double progreso, java.awt.Color color, double radio) {
		double[] p = posicionTramoRedVisual(origen, destino, progreso);

		if (p == null) {
		    return false;
		}

		FiguraMapa figura = figuraRedVisual(indice);
		figura.setLatLon(p[0], p[1]);
		figura.radioFigura = radio;
		figura.colorFigura = color;

		return true;
	}

	public int estadoVisualContenedor(ContenedorExportacion envio, String tipo) {
		// Cuatro estados para el borde del contenedor (V3). Salen del bloque en el que esta y, sin
		// bloque, del estado del envio: 0 esperando portacontenedor, 1 cargando o consolidando en el
		// origen, 2 viajando a la terminal, 3 en la terminal.
		if (RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO.equals(tipo)) {
		    return 2;
		}

		if (
		    RegistroEjecucionArco.DESCARGA_TERMINAL.equals(tipo)
		    || RegistroEjecucionArco.CONSOLIDACION_TERMINAL.equals(tipo)
		    || (tipo.isEmpty() && (envio.estadoEnvio == EstadoEnvio.DESCARGANDO || envio.diaLlegadaTerminal >= 0))
		) {
		    return 3;
		}

		if (
		    RegistroEjecucionArco.CARGA_CONSOLIDACION.equals(tipo)
		    || (tipo.isEmpty() && envio.estadoEnvio == EstadoEnvio.CARGANDO)
		) {
		    return 1;
		}

		return 0;
	}

	public java.awt.Color colorEstadoContenedor(int estado) {
		return estado == 0 ? new java.awt.Color(220, 38, 38)
		    : estado == 1 ? new java.awt.Color(245, 158, 11)
		    : estado == 2 ? new java.awt.Color(15, 23, 42)
		    : new java.awt.Color(124, 58, 237);
	}

	public void ubicarContenedorRedVisual(ContenedorExportacion envio, String tipo, java.util.HashMap<String, Integer> enSitio) {
		// Contenedor como agente en el mapa (V3): relleno por producto, borde por estado. Viajando,
		// avanza sobre el arco igual que las figuras; en un sitio se apila en una grilla debajo de la
		// ficha del sitio, corrida en pixeles para que no dependa del zoom. Solo escribe las
		// variables de dibujo del contenedor.
		int estado = estadoVisualContenedor(envio, tipo);
		envio.colorVisual = colorProductoFicha(envio.producto.ordinal());
		envio.bordeVisual = colorEstadoContenedor(estado);
		envio.tamanoVisual = 0;

		if (estado == 2) {
		    String[] extremos = modelo.extremosArcoEnvio(envio, tipo);
		    double progreso =
		        (modelo.time() - envio.diaEntradaBloque) / (envio.horasEsperadasBloque / 24.0);
		    double[] p = posicionTramoRedVisual(extremos[0], extremos[1], progreso);

		    if (p != null) {
		        envio.setLatLon(p[0], p[1]);
		        envio.dxVisual = 0;
		        envio.dyVisual = 0;
		        envio.tamanoVisual = 9;
		    }
		    return;
		}

		String sitio = estado == 3
		    ? (envio.pedido == null || envio.pedido.puertoSalida == null ? "" : envio.pedido.puertoSalida.idUbicacion)
		    : envio.idSitioOrigen;

		double[] p = sitio == null ? null : posicionRedVisual.get(sitio);

		if (p == null || sitioOculto(sitio)) {
		    return;
		}

		int k = enSitio.containsKey(sitio) ? enSitio.get(sitio) : 0;
		enSitio.put(sitio, k + 1);

		if (k >= maximoContenedoresSitioRedVisual) {
		    return;
		}

		envio.setLatLon(p[0], p[1]);
		envio.dxVisual = 1 + (k % 12) * 10;
		envio.dyVisual = 48 + (k / 12) * 10;
		envio.tamanoVisual = 8;
	}

	public void moverFigurasRedVisual() {
		// Movimiento sobre el tramo y panel instantaneo (ADR-073). Presentacion pura: recorre estado
		// ya calculado, interpola posiciones y no escribe ni una variable del modelo. Con
		// animacionRed = false no hace nada.
		if (!modelo.animacionRed || !redVisualDibujada || estadoRedVisual == null) {
		    return;
		}

		int usadas = 0;

		int contenedoresCargados = 0;
		int portacontenedoresVacios = 0;
		double toneladasHaciaTerminal = 0;

		java.util.HashMap<String, Integer> enSitio = new java.util.HashMap<String, Integer>();

		for (ContenedorExportacion envio : modelo.envios) {

		    if (
		        envio.estadoEnvio == EstadoEnvio.ENTREGADO || envio.estadoEnvio == EstadoEnvio.CANCELADO
		        || !productoVisible(envio.producto)
		    ) {
		        envio.tamanoVisual = 0;
		        continue;
		    }

		    String tipo =
		        envio.bloqueActual == null || envio.bloqueActual.isEmpty()
		            ? ""
		            : modelo.registroAuditoria.tipoArcoDeBloque(envio.bloqueActual);

		    boolean enBloque = envio.diaEntradaBloque >= 0 && envio.horasEsperadasBloque > 0;

		    // En el circuito de terminal el producto viaja a granel y recien se estiba al consolidar
		    // en el puerto: hasta ahi no hay contenedor que dibujar.
		    boolean granel =
		        !modelo.usaPortacontenedor(envio) && !"consolidarCarga".equals(envio.bloqueActual);

		    if (granel) {
		        envio.tamanoVisual = 0;
		    } else {
		        // Un contenedor viajando sin duracion conocida no se puede ubicar sobre el arco.
		        ubicarContenedorRedVisual(
		            envio, enBloque || !RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO.equals(tipo) ? tipo : "",
		            enSitio);
		    }

		    if (!enBloque) {
		        continue;
		    }

		    boolean cargado = RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO.equals(tipo);
		    boolean vacio = RegistroEjecucionArco.TERMINAL_ORIGEN_VACIO.equals(tipo);

		    if (cargado) {
		        contenedoresCargados++;
		        toneladasHaciaTerminal += envio.toneladas;

		        // El granel viaja en un camion de producto y se dibuja como tal.
		        if (granel) {
		            String[] extremos = modelo.extremosArcoEnvio(envio, tipo);
		            double progreso =
		                (modelo.time() - envio.diaEntradaBloque) / (envio.horasEsperadasBloque / 24.0);

		            if (
		                usadas < modelo.maximoFigurasRedVisual
		                && ubicarFiguraRedVisual(
		                    usadas, extremos[0], extremos[1], progreso,
		                    new java.awt.Color(234, 88, 12), 4)
		            ) {
		                usadas++;
		            }
		        }
		        continue;
		    }

		    // El portacontenedor que va vacio a buscar el contenedor sigue como figura: el contenedor
		    // todavia esta en el origen y se dibuja ahi.
		    if (!vacio) {
		        continue;
		    }

		    portacontenedoresVacios++;

		    String[] extremos = modelo.extremosArcoEnvio(envio, tipo);

		    double progreso =
		        (modelo.time() - envio.diaEntradaBloque) / (envio.horasEsperadasBloque / 24.0);

		    if (
		        usadas < modelo.maximoFigurasRedVisual
		        && ubicarFiguraRedVisual(
		            usadas, extremos[0], extremos[1], progreso,
		            new java.awt.Color(148, 163, 184), 4)
		    ) {
		        usadas++;
		    }
		}

		int camionesIda = 0;
		int camionesRegreso = 0;
		double toneladasDeProducto = 0;

		for (ViajeProducto viaje : modelo.viajesProducto) {

		    // El viaje que solo ocupa flota no mueve producto por si mismo: el movimiento fisico es el
		    // del envio a granel, que ya se dibuja arriba. Dibujarlo tambien seria mostrar dos
		    // camiones donde el modelo tiene uno.
		    if (viaje.ocupaSoloFlota || !productoVisible(viaje.producto)) {
		        continue;
		    }

		    String origen = "";
		    String destino = "";
		    double progreso = 0;
		    boolean ida = false;

		    if (
		        viaje.estado == EstadoViajeProducto.EN_TRANSITO_DESTINO
		        && viaje.diaSalida >= 0 && viaje.duracionIdaDias > 0
		    ) {
		        ida = true;
		        origen = viaje.origen;
		        destino = viaje.destino;
		        progreso = (modelo.time() - viaje.diaSalida) / viaje.duracionIdaDias;

		        camionesIda++;
		        toneladasDeProducto += viaje.toneladas;

		    } else if (
		        viaje.estado == EstadoViajeProducto.RETORNANDO
		        && viaje.diaInicioRetorno >= 0 && viaje.duracionRetornoDias > 0
		    ) {
		        origen = viaje.destino;
		        destino = viaje.origen;
		        progreso = (modelo.time() - viaje.diaInicioRetorno) / viaje.duracionRetornoDias;

		        camionesRegreso++;

		    } else {
		        continue;
		    }

		    if (
		        usadas < modelo.maximoFigurasRedVisual
		        && ubicarFiguraRedVisual(
		            usadas, origen, destino, progreso,
		            ida ? new java.awt.Color(234, 88, 12) : new java.awt.Color(253, 186, 116),
		            4)
		    ) {
		        usadas++;
		    }
		}

		for (int i = usadas; i < figurasRedVisual.size(); i++) {
		    figurasRedVisual.get(i).radioFigura = 0;
		}

		figurasRedVisualPico = Math.max(figurasRedVisualPico, usadas);

		estadoRedVisual.setText(textoEstadoRedVisual(
		    contenedoresCargados, toneladasHaciaTerminal, portacontenedoresVacios,
		    camionesIda, camionesRegreso, toneladasDeProducto, usadas));

		actualizarFichaRedVisual();
	}

	public void seleccionarSitio(String idUbicacion) {
		// Ficha del sitio (V2): un clic en el sitio la abre; otro clic en el mismo sitio o en la ficha
		// la cierra. Es presentacion pura: lee el estado y no escribe nada del modelo.
		if (!modelo.animacionRed || fondoFichaRedVisual == null) {
		    return;
		}

		sitioFichaRedVisual = idUbicacion.equals(sitioFichaRedVisual) ? null : idUbicacion;
		actualizarFichaRedVisual();
	}

	public void registrarHistorialRedVisual() {
		// Stock por producto al cierre de cada dia, sitio por sitio, para la serie de la ficha. Solo
		// guarda los ultimos DIAS_FICHA dias; con animacionRed = false no se llama.
		int dia = Math.min(modelo.diaCampania(), modelo.datos.escenario.duracionCampaniaDias);
		TipoProducto[] productos = TipoProducto.values();

		for (String id : posicionRedVisual.keySet()) {
		    java.util.ArrayDeque<double[]> serie = historialRedVisual.get(id);

		    if (serie == null) {
		        serie = new java.util.ArrayDeque<double[]>();
		        historialRedVisual.put(id, serie);
		    }

		    double[] punto = new double[productos.length + 1];
		    punto[0] = dia;

		    for (int i = 0; i < productos.length; i++) {
		        punto[i + 1] = modelo.inventario.stock(id, productos[i]);
		    }

		    if (!serie.isEmpty() && serie.peekLast()[0] == dia) {
		        serie.pollLast();
		    }

		    serie.addLast(punto);

		    while (serie.size() > DIAS_FICHA) {
		        serie.pollFirst();
		    }
		}
	}

	public static final int DIAS_FICHA = 30;
	public static final double X_FICHA = 2700;
	public static final double Y_FICHA = -385;
	public static final double ANCHO_FICHA = 440;
	public static final double ALTO_FICHA = 200;
	public static final double ALTO_SERIE_FICHA = 60;

	public void crearFichaRedVisual() {
		// Figuras de la ficha: se crean una vez y quedan ocultas hasta el primer clic.
		final VistaRed vista = this;

		fondoFichaRedVisual = new com.anylogic.engine.presentation.ShapeRectangle() {
		    @Override
		    public boolean onClick(double x, double y) {
		        vista.sitioFichaRedVisual = null;
		        vista.actualizarFichaRedVisual();
		        return true;
		    }
		};

		fondoFichaRedVisual.setX(X_FICHA);
		fondoFichaRedVisual.setY(Y_FICHA);
		fondoFichaRedVisual.setWidth(ANCHO_FICHA);
		fondoFichaRedVisual.setHeight(ALTO_FICHA);
		fondoFichaRedVisual.setFillColor(new java.awt.Color(248, 250, 252));
		fondoFichaRedVisual.setLineColor(new java.awt.Color(30, 58, 95));
		fondoFichaRedVisual.setLineWidth(1);
		fondoFichaRedVisual.setVisible(false);
		modelo.presentation.add(fondoFichaRedVisual);

		textoFichaRedVisual = textoFicha(X_FICHA + 8, Y_FICHA + 6, java.awt.Font.BOLD, com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);
		pieFichaRedVisual = textoFicha(X_FICHA + 8, Y_FICHA + 80, java.awt.Font.PLAIN, com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		// Tabla por producto: una columna de texto por dato, alineada a la derecha, para que los
		// numeros queden encolumnados con cualquier fuente.
		columnasFichaRedVisual.add(textoFicha(X_FICHA + 8, Y_FICHA + 24, java.awt.Font.PLAIN, com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT));

		for (double x : new double[] {135, 210, 285, 360, 428}) {
		    columnasFichaRedVisual.add(textoFicha(X_FICHA + x, Y_FICHA + 24, java.awt.Font.PLAIN, com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_RIGHT));
		}

		int productos = TipoProducto.values().length;
		double paso = (ANCHO_FICHA - 16) / DIAS_FICHA;

		for (int dia = 0; dia < DIAS_FICHA; dia++) {
		    for (int p = 0; p < productos; p++) {
		        com.anylogic.engine.presentation.ShapeRectangle barra = new com.anylogic.engine.presentation.ShapeRectangle();
		        barra.setX(X_FICHA + 8 + dia * paso);
		        barra.setY(Y_FICHA + ALTO_FICHA - 6);
		        barra.setWidth(paso - 3);
		        barra.setHeight(0);
		        barra.setFillColor(colorProductoFicha(p));
		        barra.setLineColor(null);
		        barra.setVisible(false);
		        modelo.presentation.add(barra);
		        barrasFichaRedVisual.add(barra);
		    }
		}
	}

	public com.anylogic.engine.presentation.ShapeText textoFicha(double x, double y, int estilo, com.anylogic.engine.presentation.TextAlignment alineacion) {
		com.anylogic.engine.presentation.ShapeText texto =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, x, y, 0, new java.awt.Color(30, 41, 59),
		        "", new java.awt.Font("SansSerif", estilo, 11), alineacion);

		texto.setX(x);
		texto.setY(y);
		texto.setVisible(false);
		modelo.presentation.add(texto);
		return texto;
	}

	public java.awt.Color colorProductoFicha(int indice) {
		// Los mismos colores que las barras de cada sitio: jugo naranja, cascara verde, aceite amarillo.
		String producto = TipoProducto.values()[indice].name();
		return "JUGO".equals(producto) ? new java.awt.Color(-1406444)
		    : "CASCARA".equals(producto) ? new java.awt.Color(-11757252)
		    : "ACEITE".equals(producto) ? new java.awt.Color(-2703832)
		    : new java.awt.Color(148, 163, 184);
	}

	public void actualizarFichaRedVisual() {
		if (fondoFichaRedVisual == null) {
		    return;
		}

		String id = sitioFichaRedVisual;
		boolean visible = id != null;

		fondoFichaRedVisual.setVisible(visible);
		textoFichaRedVisual.setVisible(visible);
		pieFichaRedVisual.setVisible(visible);

		for (com.anylogic.engine.presentation.ShapeText columna : columnasFichaRedVisual) {
		    columna.setVisible(visible);
		}

		for (com.anylogic.engine.presentation.ShapeRectangle barra : barrasFichaRedVisual) {
		    barra.setVisible(false);
		}

		if (!visible) {
		    return;
		}

		escribirFichaSitio(id);

		// Serie de stock: una columna por dia, apilada por producto, sobre la capacidad declarada
		// del sitio (o sobre el maximo de la serie si el sitio no declara capacidad).
		java.util.ArrayDeque<double[]> serie = historialRedVisual.get(id);

		if (serie == null || serie.isEmpty()) {
		    return;
		}

		int productos = TipoProducto.values().length;
		double tope = Math.max(capacidadNodoRedVisual(id), maximoSerieFicha(serie));

		if (tope <= 0) {
		    return;
		}

		double base = Y_FICHA + ALTO_FICHA - 6;
		int columna = DIAS_FICHA - serie.size();

		for (double[] punto : serie) {
		    double y = base;

		    for (int p = 0; p < productos; p++) {
		        double alto = ALTO_SERIE_FICHA * Math.min(1, punto[p + 1] / tope);
		        com.anylogic.engine.presentation.ShapeRectangle barra = barrasFichaRedVisual.get(columna * productos + p);
		        y -= alto;
		        barra.setY(y);
		        barra.setHeight(alto);
		        barra.setVisible(alto > 0);
		    }

		    columna++;
		}
	}

	public double maximoSerieFicha(java.util.ArrayDeque<double[]> serie) {
		double maximo = 0;

		for (double[] punto : serie) {
		    double total = 0;
		    for (int i = 1; i < punto.length; i++) {
		        total += punto[i];
		    }
		    maximo = Math.max(maximo, total);
		}

		return maximo;
	}

	public void escribirFichaSitio(String id) {
		DatosEntrada.Ubicacion u = modelo.datos.ubicacion(id);
		String tipo = u == null ? "" : u.tipo.toLowerCase();
		int dia = Math.min(modelo.diaCampania(), modelo.datos.escenario.duracionCampaniaDias);

		textoFichaRedVisual.setText(id + " · " + tipo + " · dia " + dia + "      (clic para cerrar)");

		String[] columnas = {"tn", "stock", "reservado", "disponible", "capacidad", "libre"};

		for (TipoProducto producto : TipoProducto.values()) {
		    double stock = modelo.inventario.stock(id, producto);
		    double reservado = modelo.inventario.reservado(id, producto);
		    double capacidad = capacidadProductoRedVisual(id, producto);
		    boolean declarada = "PLANTA".equals(id) || modelo.datos.capacidad(id, producto) != null;

		    columnas[0] += "\n" + producto.name().charAt(0) + producto.name().substring(1).toLowerCase();
		    columnas[1] += "\n" + numeroFicha(stock);
		    columnas[2] += "\n" + numeroFicha(reservado);
		    columnas[3] += "\n" + numeroFicha(Math.max(0, stock - reservado));
		    columnas[4] += "\n" + (declarada ? numeroFicha(capacidad) : "-");
		    columnas[5] += "\n" + (declarada ? numeroFicha(Math.max(0, capacidad - stock)) : "-");
		}

		for (int i = 0; i < columnas.length; i++) {
		    columnasFichaRedVisual.get(i).setText(columnas[i]);
		}

		java.util.ArrayDeque<double[]> serie = historialRedVisual.get(id);

		pieFichaRedVisual.setText(
		    textoColaSitio(id)
		    + "\n" + textoCargosSitio(id)
		    + "\nStock de los ultimos " + DIAS_FICHA + " dias, por producto (tope "
		    + numeroFicha(Math.max(capacidadNodoRedVisual(id), serie == null ? 0 : maximoSerieFicha(serie))) + " tn)");
	}

	public String numeroFicha(double valor) {
		return String.format(new java.util.Locale("es", "AR"), "%,.0f", valor);
	}

	public String textoColaSitio(String id) {
		// Contenedores que estan ahora en el sitio: esperando portacontenedor o en una operacion
		// del sitio (carga, descarga, consolidacion). Los que viajan no cuentan.
		int esperando = 0;
		int operando = 0;

		for (ContenedorExportacion envio : modelo.envios) {

		    if (envio.estadoEnvio == EstadoEnvio.ENTREGADO || envio.bloqueActual == null || envio.bloqueActual.isEmpty()) {
		        continue;
		    }

		    String tipo = modelo.registroAuditoria.tipoArcoDeBloque(envio.bloqueActual);

		    if (RegistroEjecucionArco.ESPERA_PORTACONTENEDOR.equals(tipo)) {
		        if (id.equals(envio.idSitioOrigen)) {
		            esperando++;
		        }
		        continue;
		    }

		    if (
		        tipo.isEmpty()
		        || RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO.equals(tipo)
		        || RegistroEjecucionArco.TERMINAL_ORIGEN_VACIO.equals(tipo)
		    ) {
		        continue;
		    }

		    if (id.equals(modelo.extremosArcoEnvio(envio, tipo)[0])) {
		        operando++;
		    }
		}

		return "Ahora: " + esperando + " cont. esperando portacontenedor, " + operando + " en operacion";
	}

	public String textoCargosSitio(String id) {
		// Cargos acumulados en la campania: los mismos de acumulados_sitio.csv.
		if ("PLANTA".equals(id)) {
		    return "Cargos: consolidacion " + numeroFicha(modelo.planta.costoConsolidacionAcumulado) + " USD";
		}

		for (Deposito d : modelo.depositos) {
		    if (id.equals(d.idUbicacion)) {
		        return "Cargos: almacenaje " + numeroFicha(d.costoAlmacenamientoAcumulado)
		            + " · consolidacion " + numeroFicha(d.costoConsolidacionAcumulado)
		            + " · cross dock " + numeroFicha(d.costoCrossDockAcumulado) + " USD";
		    }
		}

		for (Terminal t : modelo.terminales) {
		    if (id.equals(t.idUbicacion)) {
		        return "Cargos: consolidacion " + numeroFicha(t.costoConsolidacionAcumulado) + " USD";
		    }
		}

		return "Cargos: -";
	}

	public String textoEstadoRedVisual(int contenedoresCargados, double toneladasHaciaTerminal, int portacontenedoresVacios, int camionesIda, int camionesRegreso, double toneladasDeProducto, int figuras) {
		// Panel "ahora mismo": el instante, que es lo unico que ninguna tabla exportada puede dar.
		// La parte de bloques la publica C-05 al cierre del dia y se muestra tal cual: contarla otra
		// vez aca seria una segunda cuenta del mismo hecho.
		int enMovimiento =
		    contenedoresCargados + portacontenedoresVacios + camionesIda + camionesRegreso;

		StringBuilder texto = new StringBuilder("Ahora mismo   dia ");

		texto.append(Math.round(modelo.time() * 100) / 100.0)
		    .append("\n   contenedores hacia la terminal: ").append(contenedoresCargados)
		    .append("   ").append(Math.round(toneladasHaciaTerminal)).append(" tn")
		    .append("\n   portacontenedores vacios al origen: ").append(portacontenedoresVacios)
		    .append("\n   camiones de producto: ").append(camionesIda).append(" cargados   ")
		    .append(camionesRegreso).append(" de regreso   ")
		    .append(Math.round(toneladasDeProducto)).append(" tn");

		if (figuras < enMovimiento) {
		    texto.append("\n   figuras dibujadas: ").append(figuras).append(" de ")
		        .append(enMovimiento).append(" (tope maximoFigurasRedVisual)");
		}

		int diaCierre = Math.min(modelo.diaCampania(), modelo.datos.escenario.duracionCampaniaDias);

		texto.append("\n\nEnvios en curso por bloque, cierre del dia ").append(diaCierre)
		    .append(" (C-05)")
		    .append("\n   en curso: ").append(modelo.enviosEnCurso)
		    .append("   ").append(Math.round(modelo.toneladasEnviosEnCurso)).append(" tn")
		    .append("   retenidos: ").append(modelo.enviosRetenidos);

		if (modelo.detalleEnviosEnCurso.isEmpty()) {
		    texto.append("\n   ningun bloque retiene envios");
		} else {
		    texto.append("\n   ").append(modelo.detalleEnviosEnCurso.replace(" · ", "\n   "));
		}

		return texto.toString();
	}

	public String textoTramosRedVisual() {
		// Los cinco tramos que mas movieron, que es lo que el grosor del arco no alcanza a decir con
		// precision. Sale del mismo acumulador que dibuja los arcos, no de una cuenta paralela.
		java.util.ArrayList<String> claves = new java.util.ArrayList<String>(flujoRedVisual.keySet());

		java.util.Collections.sort(claves, new java.util.Comparator<String>() {
		    public int compare(String a, String b) {
		        return Double.compare(flujoRedVisual.get(b)[0], flujoRedVisual.get(a)[0]);
		    }
		});

		StringBuilder texto = new StringBuilder("Tramos con mas movimiento (tn acumuladas)");

		for (int i = 0; i < Math.min(5, claves.size()); i++) {
		    double[] flujo = flujoRedVisual.get(claves.get(i));
		    texto.append("\n   ")
		        .append(claves.get(i).replace("|", " - "))
		        .append("   ")
		        .append(Math.round(flujo[0]))
		        .append(" tn en ")
		        .append(Math.round(flujo[1]))
		        .append(" movimientos");
		}

		if (claves.isEmpty()) {
		    texto.append("\n   todavia no se movio producto");
		}

		return texto.toString();
	}
}
