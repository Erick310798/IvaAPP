# Calculadora de IVA y renta

App de Android para calcular el IVA de El Salvador (13%) y el total de un alquiler o pago con renta incluida. Tiene un diseño tipo *liquid glass* sobre un fondo verde de puntos.

| Básico | Avanzado | Alquiler |
|---|---|---|
| ![Modo Básico](docs/basico-v1.2.png) | ![Modo Avanzado](docs/avanzado-v1.2.png) | ![Modo Alquiler](docs/alquiler-v1.2.png) |

## Funciones

- **Básico:** escribe el monto base, el IVA o el total y se completan los otros dos.
- **Avanzado:** suma varios productos. Calcula el precio por unidad o el subtotal que falte, con precios que incluyan o no el IVA.
- **Alquiler:** calcula el total a partir del monto por día y los días. La renta y el IVA se activan por separado.
- El total, en números y en letras, queda siempre visible abajo.
- **Copiar** y **Compartir** envían el resultado con su detalle y la fecha.

## Cómo se calcula

| Dato | Fórmula |
|---|---|
| IVA desde el monto base | `base × 0.13` |
| Base desde el total | `total ÷ 1.13` |
| Base desde el IVA | `IVA ÷ 0.13` |
| Alquiler con renta | `monto por día × 1.1111` |
| Total del alquiler | `(monto con renta + 13%) × días` |

Ejemplo: $45 por día durante 4 días, con renta e IVA, son $56.50 por día y **$226.00** en total.

Los montos se redondean a centavos en cada paso. La app es una ayuda para calcular y no sustituye la asesoría de un contador.

## Instalar

1. Descarga el APK desde la sección **Releases** de este repositorio.
2. Ábrelo en el teléfono y permite instalar apps de origen desconocido.

Requiere Android 8.0 o superior. El efecto de vidrio completo, con refracción, necesita Android 13; en versiones anteriores se muestra uno más simple.

## Compilar

Abre la carpeta en Android Studio y ejecuta el módulo `app`, o desde una terminal:

```shell
./gradlew assembleDebug        # genera el APK de prueba
./gradlew testDebugUnitTest    # ejecuta las pruebas de cálculo
```

Está hecha con Kotlin y Jetpack Compose. Los cálculos están en `app/src/main/java/com/mn23/ivaapp/calc` y la interfaz en `app/src/main/java/com/mn23/ivaapp/ui`.

## Créditos

Los títulos usan la letra [Fredoka](https://github.com/hafontia/Fredoka-One), © 2016 The Fredoka Project Authors, con licencia [SIL Open Font License 1.1](https://openfontlicense.org).

## Ramas

- `main`: versiones publicadas.
- `develop`: trabajo en curso.
