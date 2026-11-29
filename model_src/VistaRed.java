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
	public java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeOval> nodoRedVisual = new java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeOval>();
	public java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeText> etiquetaRedVisual = new java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeText>();
	public java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeLine> arcoRedVisual = new java.util.LinkedHashMap<String, com.anylogic.engine.presentation.ShapeLine>();
	public java.util.LinkedHashMap<String, double[]> flujoRedVisual = new java.util.LinkedHashMap<String, double[]>();
	public com.anylogic.engine.presentation.ShapeText rotuloRedVisual = null;
	public com.anylogic.engine.presentation.ShapeText resumenRedVisual = null;
	public java.util.ArrayList<com.anylogic.engine.presentation.ShapeOval> figurasRedVisual = new java.util.ArrayList<com.anylogic.engine.presentation.ShapeOval>();
	public com.anylogic.engine.presentation.ShapeText estadoRedVisual = null;
	public int figurasRedVisualPico = 0;
	public boolean redVisualDibujada = false;
	public boolean redVisualGeografica = false;

	public VistaRed(Main modelo) {
		this.modelo = modelo;
	}

	public String claveTramoVisual(String origen, String destino) {
		// El tramo dibujado es la infraestructura, no el sentido del viaje: la tabla Distancia
		// declara un solo sentido (ADR-061) y los dos usan la misma linea.
		return origen.compareTo(destino) <= 0 ? origen + "|" + destino : destino + "|" + origen;
	}

	public void registrarFlujoVisual(String origen, String destino, double toneladas) {
		// Acumulador de presentacion (ADR-072): da el grosor del arco. No es una fuente de verdad
		// del movimiento fisico -esa es ejecucion_arcos- y con la animacion apagada no se llena.
		if (!modelo.animacionRed || origen == null || destino == null || origen.equals(destino) || toneladas <= 0) {
		    return;
		}

		String clave = claveTramoVisual(origen, destino);
		double[] acumulado = flujoRedVisual.get(clave);

		if (acumulado == null) {
		    acumulado = new double[2];
		    flujoRedVisual.put(clave, acumulado);
		}

		acumulado[0] += toneladas;
		acumulado[1]++;
	}

	public double capacidadNodoRedVisual(String idUbicacion) {
		// Capacidad de almacenamiento declarada del nodo, sumada sobre los productos. La terminal no
		// almacena: devuelve 0 y el nodo se dibuja sin semaforo de ocupacion.
		double total = 0;

		for (TipoProducto producto : TipoProducto.values()) {
		    total +=
		        "PLANTA".equals(idUbicacion)
		        ? modelo.planta.getCapacidad(producto)
		        : modelo.datos.capacidadDeclaradaTn(idUbicacion, producto);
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

	public int columnaRedVisual(String tipo) {
		if ("PLANTA".equals(tipo)) {
		    return 0;
		}

		return "TERMINAL".equals(tipo) ? 2 : 1;
	}

	public void calcularPosicionesRedVisual() {
		// Posicion de cada nodo en el lienzo. Con coordenadas en la tabla Ubicacion el mapa es
		// geografico (ADR-072); sin ellas se dibuja el esquema por tipo de nodo, que no necesita
		// ningun dato nuevo. Las coordenadas no entran en ninguna decision: el tiempo y el costo del
		// tramo siguen saliendo de la tabla Distancia.
		posicionRedVisual.clear();

		double izquierda = 1960;
		double arriba = -840;
		double ancho = 660;
		double alto = 620;

		redVisualGeografica = !modelo.datos.ubicaciones.isEmpty();

		for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		    if (!u.tieneCoordenadas()) {
		        redVisualGeografica = false;
		    }
		}

		if (redVisualGeografica) {

		    double latMin = Double.MAX_VALUE;
		    double latMax = -Double.MAX_VALUE;
		    double lonMin = Double.MAX_VALUE;
		    double lonMax = -Double.MAX_VALUE;

		    for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		        latMin = Math.min(latMin, u.latitud);
		        latMax = Math.max(latMax, u.latitud);
		        lonMin = Math.min(lonMin, u.longitud);
		        lonMax = Math.max(lonMax, u.longitud);
		    }

		    // Proyeccion equirectangular con el meridiano corregido por la latitud media: a -30 grados
		    // un grado de longitud mide poco mas de la mitad que uno de latitud, y sin el factor el
		    // pais sale estirado.
		    double latMedia = (latMin + latMax) / 2;
		    double lonMedia = (lonMin + lonMax) / 2;
		    double factorLon = Math.cos(Math.toRadians(latMedia));

		    double anchoGrados = Math.max(0.001, (lonMax - lonMin) * factorLon);
		    double altoGrados = Math.max(0.001, latMax - latMin);
		    double escala = Math.min(ancho / anchoGrados, alto / altoGrados);

		    for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		        double x = izquierda + ancho / 2 + (u.longitud - lonMedia) * factorLon * escala;
		        double y = arriba + alto / 2 - (u.latitud - latMedia) * escala;
		        posicionRedVisual.put(u.idUbicacion, new double[] {x, y});
		    }

		    separarNodosRedVisual(izquierda, arriba, ancho, alto);

		} else {

		    int[] porTipo = new int[3];
		    int[] dibujados = new int[3];

		    for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		        porTipo[columnaRedVisual(u.tipo)]++;
		    }

		    for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		        int columna = columnaRedVisual(u.tipo);
		        int cantidad = Math.max(1, porTipo[columna]);

		        double x = izquierda + columna * ancho / 2;
		        double y = arriba + alto * (dibujados[columna] + 1.0) / (cantidad + 1.0);

		        dibujados[columna]++;
		        posicionRedVisual.put(u.idUbicacion, new double[] {x, y});
		    }
		}
	}

	public void recortarNodosRedVisual(double izquierda, double arriba, double ancho, double alto) {
		// Deja los nodos dentro del area de la vista, con margen para el titulo de arriba y para la
		// etiqueta de dos lineas que cuelga del nodo de abajo.
		for (double[] p : posicionRedVisual.values()) {
		    p[0] = Math.max(izquierda + 40, Math.min(izquierda + ancho - 40, p[0]));
		    p[1] = Math.max(arriba + 50, Math.min(arriba + alto - 40, p[1]));
		}
	}

	public void separarNodosRedVisual(double izquierda, double arriba, double ancho, double alto) {
		// Seis de los diez sitios estan en un radio de 25 km: en el mapa geografico quedarian
		// superpuestos y el nodo no se podria leer. Se separan lo minimo para distinguirlos, asi que
		// la posicion dibujada es aproximada y la geografia se conserva solo en grande. La distancia
		// que se costea es siempre la de la tabla, nunca la del dibujo.
		// La separacion minima se mide en pixeles de pantalla y tiene que dar lugar a la etiqueta de dos
		// lineas que va debajo del nodo, no solo al circulo.
		double minima = 112;
		java.util.ArrayList<String> nodos = new java.util.ArrayList<String>(posicionRedVisual.keySet());

		for (int iteracion = 0; iteracion < 600; iteracion++) {

		    boolean movido = false;

		    for (int i = 0; i < nodos.size(); i++) {
		        for (int j = i + 1; j < nodos.size(); j++) {

		            double[] a = posicionRedVisual.get(nodos.get(i));
		            double[] b = posicionRedVisual.get(nodos.get(j));

		            double dx = b[0] - a[0];
		            double dy = b[1] - a[1];
		            double distancia = Math.sqrt(dx * dx + dy * dy);

		            if (distancia >= minima) {
		                continue;
		            }

		            // Dos nodos exactamente encima: se los separa en una direccion fija para que el
		            // resultado sea el mismo en cada corrida (la vista no puede depender del azar).
		            if (distancia < 0.0001) {
		                dx = 1;
		                dy = 0;
		                distancia = 1;
		            }

		            double empuje = (minima - distancia) / 2;

		            a[0] -= dx / distancia * empuje;
		            a[1] -= dy / distancia * empuje;
		            b[0] += dx / distancia * empuje;
		            b[1] += dy / distancia * empuje;

		            movido = true;
		        }
		    }

		    // El recorte al area se hace dentro del ciclo: si se hiciera solo al final, los nodos empujados
		    // contra el borde volverian a superponerse justo donde el cumulo es mas denso.
		    recortarNodosRedVisual(izquierda, arriba, ancho, alto);

		    if (!movido) {
		        break;
		    }
		}

		recortarNodosRedVisual(izquierda, arriba, ancho, alto);
	}

	public void dibujarRedVisual() {
		// Vista de red (ADR-072). Capa de presentacion: lee estado ya calculado y no escribe nada del
		// modelo. Con animacionRed = false no se crea ninguna figura y la corrida decide igual.
		if (!modelo.animacionRed || redVisualDibujada) {
		    return;
		}

		redVisualDibujada = true;

		calcularPosicionesRedVisual();

		// Los arcos se agregan primero para que queden por debajo de los nodos.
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

		    com.anylogic.engine.presentation.ShapeLine arco =
		        new com.anylogic.engine.presentation.ShapeLine(
		            true, desde[0], desde[1], new java.awt.Color(203, 213, 225),
		            hasta[0] - desde[0], hasta[1] - desde[1], 0, com.anylogic.engine.presentation.LineStyle.LINE_STYLE_SOLID);

		    arco.setX(desde[0]);
		    arco.setY(desde[1]);
		    arco.setDx(hasta[0] - desde[0]);
		    arco.setDy(hasta[1] - desde[1]);
		    arco.setLineWidth(1);

		    modelo.presentation.add(arco);
		    arcoRedVisual.put(clave, arco);
		}

		double capacidadMaxima = 0;

		for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {
		    capacidadMaxima = Math.max(capacidadMaxima, capacidadNodoRedVisual(u.idUbicacion));
		}

		for (DatosEntrada.Ubicacion u : modelo.datos.ubicaciones) {

		    double[] p = posicionRedVisual.get(u.idUbicacion);

		    if (p == null) {
		        continue;
		    }

		    // El radio dice capacidad declarada; por area, no por radio, para no exagerar el nodo
		    // grande. La terminal no almacena y va con el radio minimo.
		    double capacidad = capacidadNodoRedVisual(u.idUbicacion);
		    double radio =
		        capacidadMaxima <= 0
		        ? 13
		        : 11 + 13 * Math.sqrt(Math.max(0, capacidad) / capacidadMaxima);

		    com.anylogic.engine.presentation.ShapeOval nodo =
		        new com.anylogic.engine.presentation.ShapeOval(
		            true, p[0], p[1], 0, new java.awt.Color(148, 163, 184),
		            colorTipoNodoRedVisual(u.tipo), radio, radio, 0, com.anylogic.engine.presentation.LineStyle.LINE_STYLE_SOLID);

		    nodo.setX(p[0]);
		    nodo.setY(p[1]);
		    nodo.setRadiusX(radio);
		    nodo.setRadiusY(radio);
		    nodo.setLineColor(colorTipoNodoRedVisual(u.tipo));
		    nodo.setLineWidth("PLANTA".equals(u.tipo) ? 3 : 2);

		    modelo.presentation.add(nodo);
		    nodoRedVisual.put(u.idUbicacion, nodo);

		    com.anylogic.engine.presentation.ShapeText etiqueta =
		        new com.anylogic.engine.presentation.ShapeText(
		            true, p[0], p[1] + radio + 4, 0, new java.awt.Color(30, 41, 59),
		            u.idUbicacion, new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 10),
		            com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_CENTER);

		    etiqueta.setX(p[0]);
		    etiqueta.setY(p[1] + radio + 4);

		    modelo.presentation.add(etiqueta);
		    etiquetaRedVisual.put(u.idUbicacion, etiqueta);
		}

		dibujarLeyendaRedVisual();
		actualizarRedVisual();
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

		com.anylogic.engine.presentation.ShapeText leyenda =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -800, 0, new java.awt.Color(71, 85, 105),
		        "Nodo: tamano = capacidad declarada, color = ocupacion"
		        + "\n   verde < 70%   ambar 70-90%   rojo > 90%   gris sin capacidad declarada"
		        + "\nBorde: azul planta, gris deposito, violeta terminal"
		        + "\nArco: grosor = toneladas movidas en la campania"
		        + "\nFigura sobre el arco: un movimiento en curso, avanzando con el reloj del modelo"
		        + "\n   azul contenedor hacia la terminal   gris portacontenedor vacio al origen"
		        + "\n   naranja camion de producto cargado   naranja claro camion de regreso"
		        + "\n"
		        + (redVisualGeografica
		            ? "\nMapa geografico. Los sitios a menos de 25 km se separan para poder leerlos:\nla posicion dibujada es aproximada y la distancia que se costea es la de la tabla."
		            : "\nEsquema por tipo de nodo: la tabla Ubicacion no trae latitud y longitud."),
		        new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		leyenda.setX(2700);
		leyenda.setY(-800);
		modelo.presentation.add(leyenda);

		resumenRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -640, 0, new java.awt.Color(30, 41, 59),
		        "", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		resumenRedVisual.setX(2700);
		resumenRedVisual.setY(-640);
		modelo.presentation.add(resumenRedVisual);

		// Panel "ahora mismo" (ADR-073). Estado instantaneo del flujo, que es lo que ningun CSV puede
		// dar: el bug de los envios congelados de ADR-063 se lee aca sin abrir una tabla.
		estadoRedVisual =
		    new com.anylogic.engine.presentation.ShapeText(
		        true, 2700, -540, 0, new java.awt.Color(30, 41, 59),
		        "", new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11), com.anylogic.engine.presentation.TextAlignment.ALIGNMENT_LEFT);

		estadoRedVisual.setX(2700);
		estadoRedVisual.setY(-540);
		modelo.presentation.add(estadoRedVisual);
	}

	public void actualizarRedVisual() {
		// Refresco diario de la vista. Solo cambia color, grosor y texto de figuras que ya existen:
		// no crea objetos por evento, que es lo que haria caer el rendimiento en una campania larga.
		if (!modelo.animacionRed || !redVisualDibujada) {
		    return;
		}

		for (String idUbicacion : nodoRedVisual.keySet()) {

		    com.anylogic.engine.presentation.ShapeOval nodo = nodoRedVisual.get(idUbicacion);

		    double capacidad = capacidadNodoRedVisual(idUbicacion);
		    double stock = stockNodoRedVisual(idUbicacion);
		    double ocupacion = capacidad <= 0 ? -1 : 100.0 * stock / capacidad;

		    nodo.setFillColor(colorOcupacionRedVisual(ocupacion));

		    com.anylogic.engine.presentation.ShapeText etiqueta = etiquetaRedVisual.get(idUbicacion);

		    // Nombre y ocupacion en dos lineas: en el cumulo de Tucuman una sola linea se solapa con la
		    // etiqueta del sitio vecino y no se puede leer ninguna de las dos.
		    etiqueta.setText(
		        idUbicacion
		        + (capacidad > 0
		            ? "\n" + Math.round(stock) + " / " + Math.round(capacidad) + " tn"
		            : "\n" + Math.round(stock) + " tn"));
		}

		double toneladasMaximas = 0;

		for (double[] flujo : flujoRedVisual.values()) {
		    toneladasMaximas = Math.max(toneladasMaximas, flujo[0]);
		}

		for (String clave : arcoRedVisual.keySet()) {

		    com.anylogic.engine.presentation.ShapeLine arco = arcoRedVisual.get(clave);
		    double[] flujo = flujoRedVisual.get(clave);
		    double toneladas = flujo == null ? 0 : flujo[0];

		    if (toneladas <= 0 || toneladasMaximas <= 0) {
		        arco.setLineWidth(1);
		        arco.setColor(new java.awt.Color(214, 221, 231));
		        continue;
		    }

		    arco.setLineWidth(1 + 7 * Math.sqrt(toneladas / toneladasMaximas));
		    arco.setColor(new java.awt.Color(37, 99, 235));
		}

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

	public com.anylogic.engine.presentation.ShapeOval figuraRedVisual(int indice) {
		// Pool de figuras: se crean una vez y se reusan viaje tras viaje. Crear una figura por
		// movimiento y descartarla al llegar haria crecer el arbol de presentacion durante toda la
		// campania, que es lo que degrada la corrida larga.
		while (figurasRedVisual.size() <= indice) {

		    com.anylogic.engine.presentation.ShapeOval figura =
		        new com.anylogic.engine.presentation.ShapeOval(
		            true, 0, 0, 0, new java.awt.Color(255, 255, 255),
		            new java.awt.Color(37, 99, 235), 5, 5, 0,
		            com.anylogic.engine.presentation.LineStyle.LINE_STYLE_SOLID);

		    figura.setRadiusX(5);
		    figura.setRadiusY(5);
		    figura.setLineWidth(1);
		    figura.setVisible(false);

		    modelo.presentation.add(figura);
		    figurasRedVisual.add(figura);
		}

		return figurasRedVisual.get(indice);
	}

	public boolean ubicarFiguraRedVisual(int indice, String origen, String destino, double progreso, java.awt.Color color, double radio) {
		// Interpolacion lineal sobre el arco dibujado. El avance sale del reloj del motor y de la
		// duracion que el modelo ya fijo para ese bloque: la figura no tiene una velocidad propia
		// ni usa la distancia geometrica de la pantalla.
		double[] desde = posicionRedVisual.get(origen);
		double[] hasta = posicionRedVisual.get(destino);

		if (desde == null || hasta == null || origen.equals(destino)) {
		    return false;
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

		com.anylogic.engine.presentation.ShapeOval figura = figuraRedVisual(indice);

		figura.setX(desde[0] + dx * avance + desvioX);
		figura.setY(desde[1] + dy * avance + desvioY);
		figura.setRadiusX(radio);
		figura.setRadiusY(radio);
		figura.setFillColor(color);
		figura.setVisible(true);

		return true;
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

		for (ContenedorExportacion envio : modelo.envios) {

		    if (
		        envio.estadoEnvio == EstadoEnvio.ENTREGADO
		        || envio.bloqueActual == null
		        || envio.bloqueActual.isEmpty()
		        || envio.diaEntradaBloque < 0
		        || envio.horasEsperadasBloque <= 0
		    ) {
		        continue;
		    }

		    String tipo = modelo.registroAuditoria.tipoArcoDeBloque(envio.bloqueActual);

		    boolean cargado = RegistroEjecucionArco.ORIGEN_TERMINAL_CARGADO.equals(tipo);
		    boolean vacio = RegistroEjecucionArco.TERMINAL_ORIGEN_VACIO.equals(tipo);

		    // Solo los dos bloques que son movimiento entre sitios. Cargar, descargar y consolidar
		    // pasan dentro de un sitio -la figura quedaria quieta sobre el nodo- y la cola de
		    // portacontenedor es espera de un recurso finito, no un viaje.
		    if (!cargado && !vacio) {
		        continue;
		    }

		    if (cargado) {
		        contenedoresCargados++;
		        toneladasHaciaTerminal += envio.toneladas;
		    } else {
		        portacontenedoresVacios++;
		    }

		    String[] extremos = modelo.extremosArcoEnvio(envio, tipo);

		    double progreso =
		        (modelo.time() - envio.diaEntradaBloque) / (envio.horasEsperadasBloque / 24.0);

		    if (
		        usadas < modelo.maximoFigurasRedVisual
		        && ubicarFiguraRedVisual(
		            usadas, extremos[0], extremos[1], progreso,
		            cargado ? new java.awt.Color(37, 99, 235) : new java.awt.Color(148, 163, 184),
		            cargado ? 5 : 4)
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
		    if (viaje.ocupaSoloFlota) {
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
		    figurasRedVisual.get(i).setVisible(false);
		}

		figurasRedVisualPico = Math.max(figurasRedVisualPico, usadas);

		estadoRedVisual.setText(textoEstadoRedVisual(
		    contenedoresCargados, toneladasHaciaTerminal, portacontenedoresVacios,
		    camionesIda, camionesRegreso, toneladasDeProducto, usadas));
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
