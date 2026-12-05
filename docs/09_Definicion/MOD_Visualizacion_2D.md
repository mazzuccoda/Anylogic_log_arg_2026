# Propuesta: visualización 2D de la red

[← Volver al índice](../README.md)

**Estado:** propuesta, sin código. Parte de la vista de red actual (ADR-072, ADR-073, ADR-078).

## 1. Punto de partida

- La vista de red la dibuja `VistaRed` con figuras sueltas (`ShapeOval`, `ShapeLine`, `ShapeText`) sobre la presentación de `Main`. Los agentes `Planta`, `Deposito`, `Terminal`, `ContenedorExportacion` y `Portacontenedor` **no tienen presentación propia**.
- Las posiciones salen de `latitud` / `longitud` de la hoja `Ubicacion`, y si faltan se usan tres columnas por tipo de sitio. Los colores muestran la ocupación del día y el grosor de los arcos, las toneladas acumuladas.
- Desde ADR-077, depósitos y terminales son poblaciones (`redDepositos`, `redTerminales`) creadas desde `Ubicacion`. Eso permite que **cada sitio se dibuje a sí mismo**: un depósito nuevo en el Excel aparece en la vista sin tocar el dibujo.

## 2. Regla

La visualización sólo lee estado. Con `animacionRed = false` no se crea nada, y la campaña del maestro tiene que seguir saliendo idéntica byte a byte a la línea base en cada etapa. No se usan bloques `MoveTo` ni ruteo GIS para mover agentes, porque cambiarían los tiempos que hoy fija el flujo. El mapa no calcula distancias ni tiempos: siguen saliendo del maestro.

## 3. Base: mapa GIS real desde V1

Decidido: el mapa GIS es la base de la vista desde V1 (antes era V5 opcional).

**Verificado en PLE 8.9.9:** el ejemplo `Supply Chain GIS - Phase 1` que trae la instalación corre en PLE y muestra los mosaicos de OpenStreetMap, en el editor y en la ventana de corrida. Las 10 filas de `Ubicacion` del maestro tienen `latitud` y `longitud`.

**Cómo se arma:**
- Un mapa GIS en `Main` como espacio de los agentes. `Planta`, `redDepositos` y `redTerminales` se ubican con su `latitud` y `longitud` al crearse; un sitio nuevo en `Ubicacion` aparece en su lugar real.
- Arcos por la ruta por calle, sólo para dibujar (ADR-080); si el servicio de rutas no responde, el arco queda recto. Tiempos y costos siguen saliendo de `Distancia`.
- Las figuras de movimiento de hoy pasan al mapa con la misma interpolación, y se recalculan en cada paso para seguir el zoom y el desplazamiento.
- `VistaRed` deja de calcular columnas y separaciones; la posición la da el mapa.

**El problema de escala:** la planta y 6 depósitos están en un radio de unos 30 km alrededor de Tucumán, y RUTA9, DODERO, ZARATE y T4 están a unos 1.100 km, cerca de Buenos Aires. En la vista completa, los sitios de Tucumán quedan uno encima del otro. Por eso la vista tiene tres botones de encuadre:

| Botón | Encuadre |
|---|---|
| Red completa | Tucumán a Buenos Aires, con los sitios de Tucumán agrupados en un solo símbolo con el total |
| Tucumán | planta y depósitos de origen |
| Puertos | RUTA9, DODERO, ZARATE y T4 |

**Riesgos:**
- Sin internet, el mapa se ve gris pero el modelo corre igual. Los resultados no dependen del mapa.
- Agregar el espacio GIS a `Main` cambia cómo AnyLogic ubica los agentes. Se verifica en V1 con la comparación byte a byte.
- Los mosaicos de OpenStreetMap tienen límites de uso. Para uso interno alcanzan; para un tablero público hay que usar otro proveedor.

## 4. Etapas

| Etapa | Qué | Resultado visible |
|---|---|---|
| V1 (**hecha**, ADR-079) | **Mapa GIS y sitios con presentación propia.** Mapa GIS en `Main`, botones de encuadre y arcos rectos. `Planta`, `Deposito` y `Terminal` se ubican por `latitud` y `longitud` y dibujan ícono por tipo, nombre, barra de ocupación por producto (jugo, cáscara, aceite) y posiciones de consolidación y cross dock usadas hoy. Los nodos de `ShapeOval` se retiran. | cada sitio en su lugar real, con cuánto tiene y de qué producto; con una fila nueva en `Ubicacion` el sitio aparece solo |
| V1b (**hecha**, ADR-080) | **Arcos por calle.** Cada tramo se dibuja con la ruta por calle del servicio de AnyLogic y las figuras avanzan sobre ella con el mismo avance de ADR-073. La leyenda compara el largo de la ruta con `Distancia`. | se ve por dónde va la carga; los tramos de `Distancia` muy distintos de la ruta quedan señalados |
| V2 (**hecha**, ADR-081) | **Ficha al hacer clic.** Al hacer clic en un sitio se abre un panel con stock, reservado y libre por producto, cola de espera, cargos acumulados y una mini serie de stock de los últimos 30 días. | se responde "qué pasa en NORRY" sin ir a los CSV |
| V3 (**hecha**, ADR-083) | **Contenedores como agentes en el mapa.** `ContenedorExportacion` recibe una presentación (color por producto y borde por estado) y `VistaRed` lo ubica en cada paso de animación con la misma interpolación que usa hoy para las figuras. Los camiones de producto (`ViajeProducto`, clase Java) siguen como figuras. | se ve cada contenedor viajando y dónde se acumulan |
| V4 (**hecha**, ADR-084) | **Capas y filtros.** Botones para filtrar por producto, alternar entre el flujo del día y el acumulado, mostrar sólo los sitios en rojo, y una leyenda con el día y los KPIs de cabecera. | una sola vista sirve para varias preguntas |

Cada etapa va en su propia PR, con Build en PLE, la campaña del maestro y la comparación byte a byte, como en las etapas 0 a 5.

## 5. Fuera de alcance

- La reproducción de la campaña desde los CSV de auditoría (`ejecucion_arcos`, `snapshot_inventario`). Le corresponde al tablero web, que no depende de AnyLogic.
- La 3D.

- El ruteo por calles para tiempos o costos: la ruta por calle sólo se dibuja (ADR-080).

## 6. Decisiones

1. Base de la vista: **mapa GIS real desde V1** (decidido).
