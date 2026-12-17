# Step Streak

Contador de pasos por minuto para Android. Mide el ritmo en tiempo real, sigue
contando con la pantalla apagada y guarda un historial por día, semana y mes con
exportación a PDF y CSV.

**Creado por Sentido Digital**

**Descargar APK:**
- Estándar: [StepStreak.apk](https://github.com/sentidodigital-ariel/step-streak/releases/download/v1.1/StepStreak.apk)
- Edición Ultra (S23 Ultra y similares): [StepStreakUltra.apk](https://github.com/sentidodigital-ariel/step-streak/releases/download/v1.1-ultra/StepStreakUltra.apk)

---

## Qué hace

- **Velocímetro**: cadencia en vivo sobre una ventana corta de 20 segundos, para
  que el número reaccione rápido al empezar o dejar de caminar. Debajo muestra
  la velocidad estimada en **km/h** y la zona de intensidad:
  - menos de 60 pasos/min → *reposo*
  - 60 a 99 → *paseo*
  - **100 a 129 → paso firme** (umbral de caminata de intensidad moderada)
  - 130 o más → *rápido*
- **Cadencia media del minuto**: los pasos reales del último minuto, más estable
  que la lectura instantánea, también visible en la pantalla principal.
- **Racha**: días consecutivos cumpliendo la meta. Si hoy todavía no llegaste, la
  racha se cuenta desde ayer y no se corta hasta que termina el día. El informe
  PDF también la incluye.
- **Distancia estimada** del día en kilómetros, calculada con la zancada.
- **Conteo en segundo plano**: corre como servicio en primer plano, así que
  sigue midiendo con la app cerrada y la pantalla bloqueada. Vuelve a arrancar
  solo después de reiniciar el teléfono (se puede desactivar en Ajustes).
- **Historial** en tres vistas, con detalle al tocar una barra o un día:
  - *Hoy*: barras por hora (24 posiciones).
  - *Semana*: últimos 7 días.
  - *Mes*: calendario con la intensidad de cada día.
- **Ajustes**: meta diaria, zancada, arranque automático, color de la app y
  borrado completo del historial.
- **Informes**: PDF con total, promedio, mejor día, racha y gráfico; o CSV con el
  detalle por hora o por día. Se guardan en `Descargas/StepStreak`.
- **Compartir el PDF**: abre el selector de Android para mandarlo por WhatsApp,
  mail o guardarlo en Drive, sin pasar por el explorador de archivos.
- **Recordatorio diario**: a la hora que elijas, avisa cuántos pasos faltan para
  la meta y cuántos días de racha están en juego. Si el día ya está cumplido, no
  molesta.
- **Widget** de pantalla de inicio con los pasos de hoy, la distancia y la racha.
- **Color de la app**: cinco acentos (Celeste, Lima, Naranja, Violeta y Rosa)
  que cambian el anillo, el velocímetro, los gráficos, los botones y el widget.
- **Icono con pisadas**: la app y la notificación usan dos pisadas, para no
  confundir el aviso con la señal del teléfono.

## Edición Ultra

Step Streak Ultra es un **APK aparte** (package
`com.sentidodigital.stepstreak.ultra`) pensado para el Samsung Galaxy S23 Ultra
y teléfonos similares. Se puede instalar junto a la versión estándar: cada una
lleva su propio historial y sus propios ajustes.

Aprovecha los sensores extra cuando el teléfono los tiene:

- **Detector de pasos** (`TYPE_STEP_DETECTOR`): entrega un evento por paso, así
  el velocímetro y las zonas de intensidad reaccionan al instante. El podómetro
  (`TYPE_STEP_COUNTER`) sigue siendo la fuente del total diario, de modo que no
  se cuentan pasos dos veces.
- **Barómetro** (`TYPE_PRESSURE`): estima los **pisos subidos** (un piso cada
  3 metros de ascenso) y los muestra debajo de la distancia en la pantalla
  principal. Solo cuenta mientras hay pasos recientes, así que ignora ascensores
  y cambios de clima.
- **Ajustes → Sensores Ultra**: muestra cuáles de esos sensores tiene el
  teléfono. Si falta alguno, la app sigue funcionando como la estándar.

Se compila con `.\build.ps1 -Edition Ultra` y genera `StepStreakUltra.apk`.

## Instalación

1. Descargá el APK que corresponda desde [Releases](https://github.com/sentidodigital-ariel/step-streak/releases)
   (`StepStreak.apk` o `StepStreakUltra.apk`), o generalo con `.\build.ps1` /
   `.\build.ps1 -Edition Ultra`, y copialo al teléfono.
2. Abrilo y aceptá la instalación de orígenes desconocidos si Android la pide.
3. Al abrir la app, tocá **Iniciar conteo** y concedé los permisos:
   - *Actividad física* → necesario para leer el podómetro (Android 10+).
   - *Notificaciones* → para el aviso permanente del conteo (Android 13+).

Sin el sensor de podómetro (`TYPE_STEP_COUNTER`) la app lo avisa y no inicia.
La gran mayoría de los teléfonos desde 2015 lo tienen.

Si alguna vez rechazaste el permiso de actividad física dos veces, Android deja
de mostrar el pedido. La app lo detecta y ofrece un botón para abrir los ajustes
de la aplicación, que es el único camino posible en ese caso.

## Cómo se usa

- **Meta diaria**: en Ajustes. Por defecto 8.000 pasos; el anillo de la pantalla
  principal muestra el avance contra esa meta.
- **Color de la app**: en Ajustes, elegí uno de los cinco acentos. El cambio se
  aplica al instante y también al widget.
- **Zancada**: en Ajustes, en centímetros. Sirve para estimar distancia y
  velocidad. 72 cm es un valor razonable para una persona adulta; si querés un
  número más propio, dividí una distancia conocida por la cantidad de pasos.
- **Ver detalle del gráfico**: tocá una barra (o un día del calendario) y arriba
  aparece la fecha, los pasos y los kilómetros de ese punto.
- **Borrar datos**: Ajustes → *Borrar todos los datos*. Pide confirmación y no se
  puede deshacer.
- **Recordatorio**: Ajustes → activá *Recordatorio diario* y elegí la hora. Es
  una alarma inexacta a propósito: puede sonar unos minutos después de la hora
  fijada, pero no consume batería ni pide permisos especiales. Solo avisa si
  todavía no llegaste a la meta.
- **Compartir**: Historial → *Compartir PDF*. Genera el informe y abre el
  selector de Android. No deja copia en Descargas: si lo querés archivar, usá
  *Exportar PDF*.

## Sobre la velocidad

El sensor de pasos no mide movimiento ni distancia: solo cuenta pasos. Por eso la
velocidad es una **estimación** a partir de la cadencia:

```
km/h = pasos por minuto × zancada (m) × 0,06
```

Con 72 cm de zancada, 100 pasos/min son unos 4,3 km/h. La estimación no distingue
caminar de correr y depende de que la zancada configurada sea realista. Para
velocidad exacta haría falta GPS, que consume más batería y no funciona bien bajo
techo.

## Dónde quedan los datos

- Base local SQLite (`stepstreak.db`), privada de la app. Nada sale del teléfono.
- Los ajustes se guardan en preferencias privadas de la app.
- El servicio vuelca lo acumulado a la base cada 15 segundos y al detenerse,
  así que un cierre inesperado pierde como mucho esos 15 segundos.
- Los PDF y CSV van a `Descargas/StepStreak` en Android 10 o superior.
  En versiones anteriores quedan en la carpeta privada de la app
  (`Android/data/com.sentidodigital.stepstreak/files/Downloads/StepStreak`).
- Al compartir, el PDF se copia a la caché privada de la app y solo se entrega a
  la aplicación que el usuario elija en el selector de Android. Esa copia la
  puede borrar el sistema cuando necesite espacio.

## Compilar

El proyecto se compila sin Gradle, con las herramientas del SDK de Android:

```powershell
.\build.ps1                  # versión estándar -> StepStreak.apk
.\build.ps1 -Edition Ultra   # edición Ultra    -> StepStreakUltra.apk
```

Requisitos: JDK de Android Studio, Android SDK con `build-tools` 36 y
`platforms/android-37.0`. El script compila recursos con `aapt2`, compila el
Java, pasa todo por `d8`, arma el APK, lo alinea y lo firma. Si `keystore.jks`
no existe lo genera (clave `stepstreak123`). Para la edición Ultra el script
genera un manifiesto con su propio package, label y authority de compartir,
para que pueda convivir con la versión estándar.

Para publicar una actualización encima de la instalada hay que firmar con el
mismo `keystore.jks`.

## Estructura

```
AndroidManifest.xml
build.ps1                     compilación completa + firma
keystore.jks                  clave de firma
StepStreak.apk                APK estándar listo para instalar
StepStreakUltra.apk           APK de la edición Ultra
src/com/sentidodigital/stepstreak/
    MainActivity.java         pantalla principal (anillo, racha, velocímetro, pisos Ultra)
    SettingsActivity.java     meta, zancada, color, sensores Ultra, borrar datos
    HistoryActivity.java      historial día / semana / mes + exportación
    StepService.java          servicio en primer plano + sensores
    Edition.java              distingue la edición Ultra por su package
    ElevationTracker.java     pisos subidos a partir del barómetro (Ultra)
    StepWidget.java           widget de pantalla de inicio
    Reminders.java            programación del recordatorio diario
    ReminderReceiver.java     aviso de pasos faltantes
    BootReceiver.java         reinicio automático tras apagar el equipo
    Store.java                SQLite: inserción y consultas
    Dates.java                claves de día y rangos en hora local
    RateWindow.java           ventana deslizante de pasos
    Streak.java               racha actual y mejor racha
    Prefs.java                meta, zancada, color y arranque automático
    Palette.java              colores de acento disponibles y sus derivados
    Report.java               datos calculados de un período
    PdfReport.java            generación y guardado del PDF
    CsvExport.java            exportación a CSV
    Output.java               guardado de archivos en Descargas
    Share.java                preparación del archivo para compartir
    ShareProvider.java        ContentProvider de solo lectura para el share
    RingView.java             anillo de progreso dibujado a mano
    CadenceGaugeView.java     barra de zonas de intensidad
    BarChartView.java         gráfico de barras con selección
    HeatmapView.java          calendario de intensidad
res/                          layouts, colores, textos, iconos, widget
```

## Cómo se calcula el ritmo

El sensor `TYPE_STEP_COUNTER` entrega un acumulado desde el arranque del
teléfono. La app guarda la última lectura y trabaja con la diferencia. Cada
diferencia se anota con su hora en dos colas: una de 60 segundos (cadencia media
del minuto) y otra de 20 segundos (lectura instantánea del velocímetro, que se
suaviza para que no salte). Al calcular se descarta todo lo que quedó fuera de
la ventana y se suma lo que queda.

Si el contador del sensor retrocede (reinicio del teléfono) la app reajusta la
base en lugar de restar pasos.

En la edición Ultra el ritmo se alimenta con el detector de pasos (un evento por
paso) y el contador sigue sumando el total; si el detector no está disponible,
la app vuelve sola al cálculo con el contador. Los pisos subidos salen de la
presión atmosférica: se toman lecturas del barómetro, se convierten a altura
con la fórmula estándar y se suma un piso cada 3 metros de ascenso mientras haya
pasos recientes. Al bajar o al quedarse quieto, la referencia se acomoda al
nivel actual.

---

**Creado por Sentido Digital**
