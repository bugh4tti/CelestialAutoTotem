# CelestialAutoTotem

AutoTotem para Minecraft Java **1.21.9** con Fabric. Desarrollador: Bughatti (Celestial).

## Instalación
Copia `CelestialAutoTotem.jar` y Fabric API 1.21.9 en la carpeta `mods`. Mod Menu es opcional.
El menú se abre desde Mod Menu, con la tecla **O** o escribiendo `/autototem` en el chat.
`/autototem hud` permite arrastrar el HUD.

## Comportamiento
- Nunca mueve el objeto de la ranura seleccionada (mano principal).
- Con *Offhand Protection* activada solo equipa si la segunda mano está vacía.
- *Inventory Detection* desactivada: solo busca tótems en la barra rápida.
- El retraso se revisa en cada tick, así que la precisión es de unos 50 ms.
- *Anti-ghost*: tras equipar, pide al servidor que reenvíe el inventario real.
- Con *Anti-ghost* el HUD muestra "Confirmando..." hasta que el servidor responde.
- No actúa con un cofre u otro contenedor abierto.

Muchos servidores prohíben AutoTotem. Revisa sus reglas antes de usarlo.
El mod no intenta evadir ningún anticheat.

## Descarga
https://github.com/bugh4tti/CelestialAutoTotem/releases/latest/download/CelestialAutoTotem.jar
(disponible cuando la compilación de GitHub Actions termine correctamente)
