# IsaacDroid: The Binding of Isaac para Android

**Un port no oficial de Repentance+ para cualquier móvil, tableta o consola. Trae tu propia copia del juego.**

> **Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo**
>
> IsaacDroid es una versión modificada de TboiDroid Duo 0.3.0, cambiada a partir del 25/12/2026. Es un proyecto personal e
> independiente: espi0207 no lo hace ni lo respalda. La segunda pantalla ya no está; el juego con otros y la biblioteca de mods serán
> lo siguiente, como explica [`SPEC.md`](SPEC.md). Hasta que se reescriba esta página, el resto del texto de abajo sigue
> describiendo TboiDroid Duo.

IsaacDroid ejecuta la versión de PC de **The Binding of Isaac: Repentance+** en Android (arm64), sin emulador, sin Wine y sin
Box86.

> **Jugad juntos, cerca o lejos.** Hasta cuatro, cada uno en su aparato, desde el menú Online del propio juego. En la misma wifi
> os encontráis solos; a distancia, os pasáis un código una vez. Cada uno necesita su propia copia del juego. También puede
> entrar un amigo desde el PC, con un archivo pequeño junto a su juego. [Cómo se hace](#jugar-con-otros)

<img src="docs/duo/together.webp" alt="La misma partida en cuatro aparatos a la vez: un PC con Windows, otro con Linux, una AYN Thor con sus dos pantallas y un Galaxy S24 Ultra" width="880">

Está construido sobre [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), de caos-obliquo, que fue quien primero trajo
el juego a Android. Sin ese trabajo, y los proyectos que hay detrás, este no existiría.

## Qué añade TboiDroid Duo

- **Juega con amigos, cerca o lejos.** Hasta cuatro, desde el menú Online del propio juego: en la misma wifi se encuentran solos,
  y por internet, con un código. No hace falta ninguna cuenta. Lo que os enviáis va cifrado.
- **Con un amigo en PC** (nuevo): [TboiDroid Link](pc-link/README.es.md), un archivo junto a su juego. Windows y Linux, con una guía paso a paso.
- **Tus logros, en tu cuenta de Steam**, si quieres y tiene el juego: apruebas un código en la app de Steam y nunca escribes tu contraseña.
  No hace falta para jugar: sin cuenta basta con la carpeta del juego, y el online funciona igual.
- **Una biblioteca de mods** en el menú de inicio, con lo publicado en GameBanana y el nombre de cada autor. También mods en ZIP o en carpeta.
- **Los logros siguen activos** con los dos mods con los que se entiende: Enhanced Boss Bars, que la app te descarga si quieres,
  y External Item Descriptions.
- **La partida se guarda al salir de la app**, no solo al empezar cada piso.
- **Cinco idiomas:** español, inglés, francés, alemán y ruso, en el menú de inicio. El juego pone su propia traducción, y también la japonesa, la coreana y la china.
- **Un menú de inicio** con el idioma, los mods, las partidas, la imagen y los botones táctiles.

**Aquí no se reparte nada del juego.** La APK (10 MB) no lleva ni código ni archivos suyos: un pequeño traductor convierte **tu**
`isaac-ng.exe` en código ARM64 en tu aparato, una sola vez, en unos segundos. The Binding of Isaac es © Nicalis, Inc. y Edmund
McMillen; este proyecto no tiene relación con ellos ni cuenta con su respaldo. Si te gusta el juego,
[cómpralo](https://store.steampowered.com/app/250900/).

*English version: [README.md](README.md)*

## Estado

Se puede jugar. Comprobado en el aparato: importar desde la carpeta de Steam, menús, guardados, una partida completa hasta Mamá, jefes, tiendas,
logros, mods, guardar al salir y Continuar, jugar solo con la pantalla táctil.

| Aparato | GPU | Resultado |
|---|---|---|
| AYN Thor (Android 13) | Adreno 740 | 60 fps, también con unos sesenta enemigos en la sala |
| Samsung Galaxy S24 Ultra (Android 17), con el dedo y con mando | Adreno 750 | 60 fps |

Aún no se ha probado en otros móviles ni consolas: si juegas en uno, cuenta cómo ha ido en un aviso: *Más opciones*, *Exportar el registro*.

Requisitos: cualquier aparato arm64 con Android 11 o posterior, 1,2 GB libres y Repentance+ **v1.9.7.20** de Steam.

Conviene saber:

- Se juega entre aparatos con esta app y con PC que tengan [TboiDroid Link](pc-link/README.es.md); con el resto de la gente de Steam no se puede. Todos necesitáis la misma versión, y sin más mods
  que Enhanced Boss Bars y External Item Descriptions. A distancia depende de la red: si uno de los dos usa datos móviles, funciona; si los usáis los dos, lo normal es que no.
- Con otros mods, el juego bloquea los logros hasta que venzas a Mamá, como en PC.
- Los mods que necesitan REPENTOGON, que se añade al juego de Windows, aquí hacen poco o nada. El menú te dice cuáles son.
- Muchos mods a la vez lo hacen más lento: con unos treinta, unos 45 fps en una sala corriente en una AYN Thor.
- En otros idiomas, parte del menú principal sigue en inglés.

## Instalar y jugar

1. Instala la APK de [Releases](../../releases). También puede instalarla y tenerla al día
   [Obtainium](https://github.com/ImranR98/Obtainium): añade `https://github.com/ygr671/isaacdroid` como app.
2. En el PC, en Steam: botón derecho en el juego, *Administrar*, *Ver archivos locales*. Copia esa carpeta entera, *The Binding of
   Isaac Rebirth*, a tu aparato.
3. Abre IsaacDroid, toca **Importar archivos** y elige la carpeta. Después puedes borrar la copia.
4. Toca **Jugar**. La primera vez prepara el juego a partir de tu copia (con una barra de progreso; unos 12 segundos en una AYN
   Thor).

Para traer tu progreso, copia `rep+persistentgamedata1.dat` de *Steam\userdata\\<un número>\250900\remote* (o, si no usas la nube
de Steam, de *Documentos\My Games\Binding of Isaac Repentance+*) e impórtalo en **Más opciones**. También vale una partida de
Rebirth, Afterbirth, Afterbirth+ o Repentance: el juego la convierte. La aplicación guarda copias de tu progreso mientras juegas; **Progreso anterior**, ahí mismo, recupera una.
Activa **Abrir el juego directamente** para saltarte el menú de inicio; toca la pantalla o pulsa un botón mientras
se abre para volver a él.

### Jugar con otros

- **Cerca:** conectaos a la misma wifi, o a la que comparta uno de vosotros. Uno entra en *Online*, *Public match* y crea una sala; a
  los demás les sale en la lista.
- **Lejos:** en el menú de inicio, *Jugar con otros*, activa *Jugar con amigos lejanos* y mándale tu código a tu amigo; añade también
  el suyo. Después, igual que cerca. Si la sala aún no sale, espera unos segundos y actualiza la lista.
- **Con un amigo en PC:** pone un archivo junto a su juego, una sola vez, y usa el mismo menú. [Paso a paso](pc-link/README.es.md#paso-a-paso).
- **Las semillas, las contraseñas de las salas y el chat** se escriben con el teclado de Android, que sale solo. Las semillas se pueden pegar.
- **Daily Run**, solo o en grupo (*Online*, *Daily Run*). Las clasificaciones enseñan solo tus partidas, guardadas en el aparato: no son
  las de Steam, y allí no se envía nada.

Para encontrarse, los dos aparatos dicen su dirección de internet a un pequeño servidor ([`meet/`](meet/worker.js)), que la guarda unos
segundos en memoria; después jugáis directamente, y cada uno puede ver la dirección del otro. Está apagado hasta que lo actives.

Para leer sobre el juego qué hace cada objeto está
[External Item Descriptions](https://steamcommunity.com/sharedfiles/filedetails/?id=836319872): si estás suscrito, la importación lo trae de la
carpeta del juego.

## Compilar, cómo funciona y créditos

Están en el [README en inglés](README.md#build).

## Licencia

El código de este repositorio es GPL-3.0 (mira [`LICENSE`](LICENSE)), como los proyectos de los que viene. Puedes
hacer tu propia versión: publica su código con la misma licencia, conserva los créditos y ponle su propio nombre, icono e
identificador. Los componentes de
terceros y sus licencias: [`NOTICE.md`](NOTICE.md). El juego, su código y sus datos no entran ahí y son de sus dueños.
