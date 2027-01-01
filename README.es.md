# IsaacDroid: The Binding of Isaac para Android

**Un port no oficial de Repentance+ para cualquier móvil, tableta o consola. Trae tu propia copia del juego.**

> **Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo**
>
> IsaacDroid es una versión modificada de TboiDroid Duo 0.3.0, cambiada a partir del 25/12/2026. Es un proyecto personal e
> independiente: espi0207 no lo hace ni lo respalda.

*In English: [README.md](README.md). En français : [README.fr.md](README.fr.md).*

IsaacDroid ejecuta la versión de PC de **The Binding of Isaac: Repentance+** en Android (arm64), sin emulador, sin Wine y sin
Box86.

Está construido sobre [tboi-recomp](https://github.com/caos-obliquo/tboi-recomp), de caos-obliquo, que fue quien primero trajo
el juego a Android. Sin ese trabajo, y los proyectos que hay detrás, este no existiría.

## Qué hace

- **Tus logros, en tu cuenta de Steam**, si quieres y tiene el juego: apruebas un código en la app de Steam y nunca escribes tu contraseña.
  No hace falta para jugar: sin cuenta basta con la carpeta del juego.
- **Tu tiempo de juego cuenta en Steam** con esa cuenta, mientras el juego está en primer plano y hay conexión.
- **Las mismas partidas aquí y en tu PC**, con Steam Cloud, si lo activas en *Cuenta de Steam* (al principio está desactivado). Se comparan
  antes de jugar, y la tuya sube al salir. Si han cambiado las dos, eliges tú, y la otra se guarda.
- **Tus propios mods**, añadidos desde una carpeta en el menú de inicio, donde también se pueden desactivar y quitar. La app no descarga ninguno.
- **Los logros siguen activos** con los dos mods con los que se entiende: Enhanced Boss Bars y External Item Descriptions.
- **La partida se guarda al salir de la app**, no solo al empezar cada piso (un ajuste, activado al principio).
- **Cinco idiomas:** español, inglés, francés, alemán y ruso, en el menú de inicio. El juego pone su propia traducción, y también la japonesa, la coreana y la china.
- **Un menú de inicio** con el idioma, los mods, las partidas, la imagen y los botones táctiles.

**Aquí no se reparte nada del juego.** La APK (10 MB) no lleva ni código ni archivos suyos: un pequeño traductor convierte **tu**
`isaac-ng.exe` en código ARM64 en tu aparato, una sola vez, en unos segundos. The Binding of Isaac es © Nicalis, Inc. y Edmund
McMillen; este proyecto no tiene relación con ellos ni cuenta con su respaldo. Si te gusta el juego,
[cómpralo](https://store.steampowered.com/app/250900/).

## Qué se ha quitado

TboiDroid Duo tiene más cosas. IsaacDroid deja fuera:

- **la segunda pantalla**: en un aparato con dos, la de abajo queda libre para otra cosa;
- **el juego con otros**, cerca o lejos, con TboiDroid Link para un amigo en PC;
- **la biblioteca de mods**, los mods en ZIP, y los mods y ajustes que la app ponía por su cuenta.

Si los quieres, usa [TboiDroid Duo](https://github.com/espi0207/tboidroid-duo). Lo que IsaacDroid tiene que hacer, y lo que viene
después, está en [`SPEC.md`](SPEC.md) (en inglés).

## Estado

Se puede jugar. Está hecho para la AYN Thor, el único aparato en el que se ha probado IsaacDroid como tal: jugar, los logros y el tiempo
de juego que llegan a Steam, y un lanzador que cuenta el tiempo jugado.

Las cifras de abajo se midieron con TboiDroid Duo 0.3.0; IsaacDroid usa la biblioteca nativa de la 0.3.6, que no se ha vuelto a medir:

| Aparato | GPU | Resultado |
|---|---|---|
| AYN Thor (Android 13) | Adreno 740 | 60 fps, también con unos sesenta enemigos en la sala |
| Samsung Galaxy S24 Ultra (Android 17), con el dedo y con mando | Adreno 750 | 60 fps |

Si juegas en otro aparato, cuenta cómo ha ido en un aviso: *Más opciones*, *Exportar el registro*.

Requisitos: cualquier aparato arm64 con Android 11 o posterior, 1,2 GB libres y Repentance+ **v1.9.7.22** de Steam.

Conviene saber:

- **El menú *Online* del propio juego no está soportado.** IsaacDroid no tiene juego con otros, pero el menú sigue ahí y aún puede
  encontrar aparatos en la misma red: le responde la biblioteca nativa, que sigue siendo la de TboiDroid Duo. Se irá en una versión posterior, cuando se recompile.
- Con mods que no sean Enhanced Boss Bars o External Item Descriptions, el juego bloquea los logros hasta que venzas a Mamá, como en PC.
- Los mods que necesitan REPENTOGON, que se añade al juego de Windows, aquí hacen poco o nada. El menú te dice cuáles son.
- Muchos mods a la vez lo hacen más lento: con unos treinta, unos 45 fps en una sala corriente en una AYN Thor, medidos con TboiDroid Duo.
- En otros idiomas, parte del menú principal del propio juego sigue en inglés.

## Instalar y jugar

1. Instala la APK de [Releases](../../releases). También puede instalarla y tenerla al día
   [Obtainium](https://github.com/ImranR98/Obtainium): añade `https://github.com/ygr671/isaacdroid` como app.
2. En el PC, en Steam: botón derecho en el juego, *Administrar*, *Ver archivos locales*. Copia esa carpeta entera, *The Binding of
   Isaac Rebirth*, a tu aparato.
3. Abre IsaacDroid, toca **Importar archivos** y elige la carpeta. Después puedes borrar la copia.
4. Toca **Jugar**. La primera vez prepara el juego a partir de tu copia (con una barra de progreso; unos 12 segundos en una AYN
   Thor).

Para traer tu progreso sin Steam Cloud, copia `rep+persistentgamedata1.dat` de `Steam\userdata\<un número>\250900\remote` (o, si no usas la nube
de Steam, de `Documentos\My Games\Binding of Isaac Repentance+`) e impórtalo en **Más opciones**. También vale una partida de
Rebirth, Afterbirth, Afterbirth+ o Repentance: el juego la convierte. La aplicación guarda una copia de tu progreso al abrirse el juego, si hay algo nuevo; **Progreso anterior**, ahí mismo, recupera una.
Activa **Abrir el juego directamente** para saltarte el menú de inicio; toca la pantalla o pulsa un botón mientras
se abre para volver a él.

### Mientras juegas

- **Las semillas** se escriben con el teclado de Android, que sale solo. Se pueden pegar.
- **Daily Run**: las clasificaciones enseñan solo tus partidas, guardadas en el aparato: no son
  las de Steam, y allí no se envía nada.

Para leer sobre el juego qué hace cada objeto está
[External Item Descriptions](https://steamcommunity.com/sharedfiles/filedetails/?id=836319872): si estás suscrito, está en la carpeta
`mods` del juego en tu ordenador. Copia su carpeta al dispositivo y luego ve a *Mods*, *Añadir una carpeta*.

## Compilar, cómo funciona, créditos y uso de la IA

Están en el README en inglés: [compilar](README.md#build), [cómo funciona](README.md#how-it-works), [créditos](README.md#credits) y
[uso de la IA](README.md#how-ai-was-used).

## Licencia

El código de este repositorio es GPL-3.0 (mira [`LICENSE`](LICENSE)), como los proyectos de los que viene. Puedes
hacer tu propia versión: publica su código con la misma licencia, conserva los créditos y ponle su propio nombre, icono e
identificador. Los componentes de
terceros y sus licencias: [`NOTICE.md`](NOTICE.md). El juego, su código y sus datos no entran ahí y son de sus dueños.
