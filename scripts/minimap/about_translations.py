"""Per-language translations for the Xaero's Minimap About page and short entry labels.

Covers every shipped workspace language so the About screen, menu entry buttons
and dimension/sub-world HUD names never fall back to English or show raw keys.
"""

from custom_translations import EN_CUSTOM

ABOUT_KEY_ORDER = [
    "key.categories.xaerominimap",
    "minimap.about.title",
    "minimap.about.intro",
    "minimap.about.features",
    "minimap.about.features.body",
    "minimap.about.keys",
    "minimap.about.keys.body",
    "minimap.about.waypoints",
    "minimap.about.waypoints.body",
    "minimap.about.fairplay",
    "minimap.about.fairplay.body",
    "minimap.about.port",
    "minimap.about.port.body",
    "minimap.about.footer",
    "minimap.about.openLink",
    "minimap.about.openLink.tooltip",
    "minimap.gui.about",
    "minimap.gui.settingsTitle",
    "minimap.gui.optionsButton",
    "minimap.gui.videoSettingsEntry",
    "minimap.gui.dimension.overworld",
    "minimap.gui.dimension.nether",
    "minimap.gui.dimension.end",
    "minimap.gui.dimension.unknown",
    "minimap.gui.subworld.auto",
    "minimap.gui.subworld.spawn",
]


def _gb():
    out = {k: EN_CUSTOM[k] for k in ABOUT_KEY_ORDER}
    for k, v in list(out.items()):
        v = v.replace("colors", "colours").replace("Colors", "Colours")
        v = v.replace("color", "colour").replace("Color", "Colour")
        v = v.replace("kilometers", "kilometres").replace("center", "centre").replace("Center", "Centre")
        out[k] = v
    return out


def _ca_en():
    out = _gb()
    for k in ("minimap.gui.settingsTitle", "minimap.about.features.body", "minimap.about.port.body"):
        out[k] = out[k].replace("colours", "colors").replace("colour", "color")
    return out


ABOUT_I18N = {
    "en_GB": _gb(),
    "en_AU": _gb(),
    "en_CA": _ca_en(),
    "en_PT": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "About Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap by thexaero, ported natively to Eaglercraft 1.8.8. "
            "It sails right inside yer client with no Forge mod or outside chart required."
        ),
        "minimap.about.features": "Chart & Spyglass",
        "minimap.about.features.body": (
            "Square or spinnin' circular chart showin' land depth an' slopes, biome colours, "
            "cave charts below deck, chunk lines, slime chunks, light overlay an' a radar fer "
            "nearby scallywags. Explored waters be cached an' can be stowed in the browser."
        ),
        "minimap.about.keys": "Default Belayin' Keys",
        "minimap.about.keys.body": (
            "Y opens these settin's. Hold Z to make the chart big. I an' O spy closer or farther. "
            "B drops a new marker, Numpad + drops one right away (sneak fer a temporary one) "
            "an' U opens yer marker log. Rebind 'em all in Controls."
        ),
        "minimap.about.waypoints": "Markers & Sub-Waters",
        "minimap.about.waypoints.body": (
            "Markers show on the chart an' as light beams in the world, with automatic markers "
            "where ye met Davy Jones an' 1:8 Nether conversion. Singleplayer seas use one "
            "sub-world; servers start on auto an' split when ye teleport far away."
        ),
        "minimap.about.fairplay": "Code o' Fair Play",
        "minimap.about.fairplay.body": (
            "Captains can restrict features with Xaero fair-play codes in chat: fair-play "
            "disables radar an' cave charts outside the Nether, an' no-minimap hides the "
            "whole chart. Safe Mode applies the same rules to yerself."
        ),
        "minimap.about.port": "About This Port",
        "minimap.about.port.body": (
            "A native Java port fer Eaglercraft 1.8.8 (TeaVM an' desktop LWJGL), inspired by "
            "Xaero's Minimap fer Minecraft 1.8.8. Not affiliated with thexaero. Teleportin' "
            "uses chat commands; mod-only extras like World Map sync be not included."
        ),
        "minimap.about.footer": "Original mod by thexaero. Upstream translations be CC0 1.0.",
        "minimap.about.openLink": "CurseForge Page",
        "minimap.about.openLink.tooltip": "Open the original Xaero's Minimap page on CurseForge",
        "minimap.gui.about": "About",
        "minimap.gui.settingsTitle": "Xaero's Minimap Settin's",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Uncharted Waters",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "de_DE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Über Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap von thexaero, nativ auf Eaglercraft 1.8.8 portiert. "
            "Es läuft direkt im Client – ganz ohne Forge-Mod oder externe Kartendatei."
        ),
        "minimap.about.features": "Karte & Radar",
        "minimap.about.features.body": (
            "Quadratische oder rotierende runde Minimap mit Geländetiefe und Hängen, Biomfarben, "
            "automatischen Höhlenkarten, Chunk-Raster, Slime-Chunks, Licht-Overlay und einem "
            "konfigurierbaren Kreatur-Radar. Kartenteile werden im Speicher und optional im "
            "virtuellen Dateisystem des Browsers zwischengespeichert."
        ),
        "minimap.about.keys": "Standardtasten",
        "minimap.about.keys.body": (
            "Y öffnet diese Einstellungen. Z gedrückt halten vergrößert die Minimap. I und O "
            "zoomen hinein und hinaus. B erstellt einen Wegpunkt, Numpad + sofort (beim "
            "Schleichen temporär) und U öffnet die Wegpunktliste. Alle Tasten sind unter "
            "Steuerung → Xaero's Minimap frei belegbar."
        ),
        "minimap.about.waypoints": "Wegpunkte & Unterwelten",
        "minimap.about.waypoints.body": (
            "Wegpunkte erscheinen auf der Karte und als Lichtstrahlen in der Welt, mit "
            "automatischen Todespunkten und 1:8-Umrechnung zwischen Nether und Oberwelt. "
            "Einzelspielerwelten nutzen eine Unterwelt; Server starten mit einer automatischen "
            "Unterwelt, die sich bei weiten Teleports aufteilt. Strg+Klick auf Unterwelt "
            "verwaltet globale Wegpunkte."
        ),
        "minimap.about.fairplay": "Fair-Play & Serverregeln",
        "minimap.about.fairplay.body": (
            "Server können Funktionen mit Xaero-Fair-Play-Codes im Chat einschränken: "
            "Fair-Play deaktiviert Radar und Höhlenkarten außerhalb des Nethers, no-minimap "
            "blendet die Minimap ganz aus. Der abgesicherte Modus wendet dieselben Grenzen "
            "freiwillig auf dich an."
        ),
        "minimap.about.port": "Über diesen Port",
        "minimap.about.port.body": (
            "Ein nativer Java-Port für Eaglercraft 1.8.8 (TeaVM und Desktop-LWJGL), inspiriert "
            "von Xaero's Minimap für Minecraft 1.8.8. Keine Verbindung zu thexaero. Reine "
            "Mod-Integrationen (World-Map-Sync, Server-Teleport-Plugins, verfolgte Spieler) "
            "sind nicht enthalten; Teleports nutzen Chat-Befehle."
        ),
        "minimap.about.footer": (
            "Original-Mod von thexaero. Original-Übersetzungen unter CC0 1.0 (Public Domain)."
        ),
        "minimap.about.openLink": "CurseForge-Seite",
        "minimap.about.openLink.tooltip": "Originalseite von Xaero's Minimap auf CurseForge öffnen",
        "minimap.gui.about": "Über",
        "minimap.gui.settingsTitle": "Xaero's Minimap Einstellungen",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Oberwelt",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Das Ende",
        "minimap.gui.dimension.unknown": "Unbekannte Dimension",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "fr_FR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "À propos de Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap par thexaero, porté nativement sur Eaglercraft 1.8.8. "
            "Il fonctionne directement dans le client, sans mod Forge ni fichier de carte externe."
        ),
        "minimap.about.features": "Carte et radar",
        "minimap.about.features.body": (
            "Minicarte carrée ou circulaire rotative avec profondeur du terrain et pentes, "
            "couleurs des biomes, cartes de grottes automatiques, grille de chunks, chunks à "
            "slimes, affichage de la lumière et radar d'entités configurable. Les tuiles sont "
            "mises en cache en mémoire et peuvent être enregistrées dans le navigateur."
        ),
        "minimap.about.keys": "Touches par défaut",
        "minimap.about.keys.body": (
            "Y ouvre ces paramètres. Maintenez Z pour agrandir la minicarte. I et O gèrent le "
            "zoom. B crée un repère, Pavé num. + en crée un instantanément (accroupi pour un "
            "repère temporaire) et U ouvre la liste des repères. Toutes les touches sont "
            "modifiables dans Contrôles → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Repères et sous-mondes",
        "minimap.about.waypoints.body": (
            "Les repères s'affichent sur la carte et sous forme de rayons dans le monde, avec "
            "des points de mort automatiques et la conversion 1:8 Nether/Overworld. Le solo "
            "utilise un seul sous-monde ; les serveurs démarrent en sous-monde automatique qui "
            "se divise après un long téléport. Ctrl+clic sur Sous-monde gère les repères globaux."
        ),
        "minimap.about.fairplay": "Fair-play et règles serveur",
        "minimap.about.fairplay.body": (
            "Les serveurs peuvent limiter les fonctions avec les codes fair-play Xaero dans le "
            "chat : fair-play désactive le radar et les grottes hors du Nether, et no-minimap "
            "masque toute la carte. Le mode sécurisé applique vous-même ces limites."
        ),
        "minimap.about.port": "À propos de ce portage",
        "minimap.about.port.body": (
            "Portage Java natif pour Eaglercraft 1.8.8 (TeaVM et LWJGL bureau), inspiré de "
            "Xaero's Minimap pour Minecraft 1.8.8. Non affilié à thexaero. Certaines "
            "intégrations du mod (World Map, plugins de téléportation, joueurs suivis) sont "
            "absentes ; la téléportation utilise des commandes de chat."
        ),
        "minimap.about.footer": (
            "Mod original par thexaero. Traductions d'origine sous CC0 1.0 (domaine public)."
        ),
        "minimap.about.openLink": "Page CurseForge",
        "minimap.about.openLink.tooltip": "Ouvrir la page originale de Xaero's Minimap sur CurseForge",
        "minimap.gui.about": "À propos",
        "minimap.gui.settingsTitle": "Paramètres de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minicarte...",
        "minimap.gui.videoSettingsEntry": "Minicarte...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L'End",
        "minimap.gui.dimension.unknown": "Dimension inconnue",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Apparition",
    },
    "es_ES": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Acerca de Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portado de forma nativa a Eaglercraft 1.8.8. "
            "Funciona dentro del cliente sin mod de Forge ni archivos de mapa externos."
        ),
        "minimap.about.features": "Mapa y radar",
        "minimap.about.features.body": (
            "Minimapa cuadrado o circular giratorio con profundidad del terreno y pendientes, "
            "colores de bioma, mapas de cuevas automáticos, cuadrícula de chunks, chunks de "
            "slimes, capa de luz y radar de entidades configurable. Las teselas se guardan en "
            "memoria caché y, opcionalmente, en el sistema de archivos virtual del navegador."
        ),
        "minimap.about.keys": "Controles por defecto",
        "minimap.about.keys.body": (
            "Y abre estos ajustes. Mantén Z para ampliar el minimapa. I y O acercan y alejan. "
            "B crea un waypoint, + del teclado numérico lo crea al instante (agachado para uno "
            "temporal) y U abre la lista. Todas las teclas se pueden cambiar en Controles."
        ),
        "minimap.about.waypoints": "Waypoints y submundos",
        "minimap.about.waypoints.body": (
            "Los waypoints aparecen en el mapa y como haces de luz en el mundo, con puntos de "
            "muerte automáticos y conversión 1:8 entre Nether y Overworld. Un jugador usa un "
            "solo submundo; los servidores empiezan en uno automático que se divide al "
            "teletransportarte lejos. Ctrl+clic en Submundo gestiona los waypoints globales."
        ),
        "minimap.about.fairplay": "Juego limpio y reglas del servidor",
        "minimap.about.fairplay.body": (
            "Los servidores pueden limitar funciones con los códigos fair-play de Xaero en el "
            "chat: fair-play desactiva el radar y las cuevas fuera del Nether, y no-minimap "
            "oculta el minimapa por completo. El modo seguro aplica esos mismos límites por tu cuenta."
        ),
        "minimap.about.port": "Acerca de este port",
        "minimap.about.port.body": (
            "Port nativo en Java para Eaglercraft 1.8.8 (TeaVM y LWJGL de escritorio), inspirado "
            "en Xaero's Minimap para Minecraft 1.8.8. No está afiliado a thexaero. Algunas "
            "integraciones del mod (World Map, plugins de teletransporte, jugadores rastreados) "
            "no están disponibles; el teletransporte usa comandos del chat."
        ),
        "minimap.about.footer": (
            "Mod original por thexaero. Traducciones originales bajo CC0 1.0 (dominio público)."
        ),
        "minimap.about.openLink": "Página de CurseForge",
        "minimap.about.openLink.tooltip": "Abrir la página original de Xaero's Minimap en CurseForge",
        "minimap.gui.about": "Acerca de",
        "minimap.gui.settingsTitle": "Ajustes de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "El End",
        "minimap.gui.dimension.unknown": "Dimensión desconocida",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Aparición",
    },
    "it_IT": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Informazioni su Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap di thexaero, portato nativamente su Eaglercraft 1.8.8. "
            "Funziona dentro il client senza mod Forge né file di mappa esterni."
        ),
        "minimap.about.features": "Mappa e radar",
        "minimap.about.features.body": (
            "Minimappa quadrata o circolare rotante con profondità del terreno e pendii, "
            "colori dei biomi, mappe delle caverne automatiche, griglia dei chunk, chunk di "
            "slime, indicatore di luce e radar delle entità configurabile. Le tessere restano "
            "nella cache in memoria e possono essere salvate nel file system virtuale del browser."
        ),
        "minimap.about.keys": "Comandi predefiniti",
        "minimap.about.keys.body": (
            "Y apre queste impostazioni. Tieni premuto Z per ingrandire la minimappa. I e O "
            "regolano lo zoom. B crea un waypoint, + del tastierino numerico ne crea uno subito "
            "(accovacciato per uno temporaneo) e U apre l'elenco. Tutti i tasti sono "
            "rimappabili in Controlli → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Waypoint e sottomondi",
        "minimap.about.waypoints.body": (
            "I waypoint compaiono sulla mappa e come raggi di luce nel mondo, con punti di "
            "morte automatici e conversione 1:8 tra Nether e Overworld. Il giocatore singolo "
            "usa un solo sottomondo; i server partono da uno automatico che si divide dopo "
            "teletrasporti lontani. Ctrl+clic su Sottomondo gestisce i waypoint globali."
        ),
        "minimap.about.fairplay": "Fair-play e regole del server",
        "minimap.about.fairplay.body": (
            "I server possono limitare le funzioni con i codici fair-play di Xaero in chat: "
            "fair-play disattiva radar e caverne fuori dal Nether, no-minimap nasconde del "
            "tutto la minimappa. La modalità sicura applica da sola gli stessi limiti."
        ),
        "minimap.about.port": "Informazioni su questo port",
        "minimap.about.port.body": (
            "Port Java nativo per Eaglercraft 1.8.8 (TeaVM e LWJGL desktop), ispirato a "
            "Xaero's Minimap per Minecraft 1.8.8. Non affiliato a thexaero. Alcune "
            "integrazioni della mod (World Map, plugin di teletrasporto, giocatori tracciati) "
            "non sono disponibili; il teletrasporto usa i comandi della chat."
        ),
        "minimap.about.footer": (
            "Mod originale di thexaero. Traduzioni originali sotto CC0 1.0 (pubblico dominio)."
        ),
        "minimap.about.openLink": "Pagina CurseForge",
        "minimap.about.openLink.tooltip": "Apri la pagina originale di Xaero's Minimap su CurseForge",
        "minimap.gui.about": "Informazioni",
        "minimap.gui.settingsTitle": "Impostazioni di Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimappa...",
        "minimap.gui.videoSettingsEntry": "Minimappa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L'End",
        "minimap.gui.dimension.unknown": "Dimensione sconosciuta",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "pt_PT": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Acerca do Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portado nativamente para o Eaglercraft 1.8.8. "
            "Funciona dentro do cliente sem mod Forge nem ficheiros de mapa externos."
        ),
        "minimap.about.features": "Mapa e Radar",
        "minimap.about.features.body": (
            "Minimapa quadrado ou circular rotativo com profundidade do terreno e declives, "
            "cores de bioma, mapas de cavernas automáticos, grelha de chunks, chunks de slime, "
            "indicador de luz e radar de entidades configurável. Os blocos do mapa ficam em "
            "cache e podem ser guardados no sistema de ficheiros virtual do navegador."
        ),
        "minimap.about.keys": "Controlos Predefinidos",
        "minimap.about.keys.body": (
            "Y abre estas definições. Mantém Z premido para ampliar o minimapa. I e O controlam "
            "o zoom. B cria um waypoint, + do teclado numérico cria um de imediato (agachado "
            "para temporário) e U abre a lista. Todas as teclas podem ser mudadas em Controlos."
        ),
        "minimap.about.waypoints": "Waypoints e Submundos",
        "minimap.about.waypoints.body": (
            "Os waypoints aparecem no mapa e como feixes de luz no mundo, com pontos de morte "
            "automáticos e conversão 1:8 entre Nether e Overworld. Um jogador usa um único "
            "submundo; os servidores começam num submundo automático que se divide após "
            "teletransportes longínquos. Ctrl+clique em Submundo gere os waypoints globais."
        ),
        "minimap.about.fairplay": "Fair-Play e Regras do Servidor",
        "minimap.about.fairplay.body": (
            "Os servidores podem restringir funcionalidades com os códigos fair-play do Xaero "
            "no chat: fair-play desativa o radar e as cavernas fora do Nether, e no-minimap "
            "oculta o minimapa por completo. O Modo Seguro aplica os mesmos limites a ti próprio."
        ),
        "minimap.about.port": "Acerca Deste Port",
        "minimap.about.port.body": (
            "Port nativo em Java para o Eaglercraft 1.8.8 (TeaVM e LWJGL de computador), "
            "inspirado no Xaero's Minimap para Minecraft 1.8.8. Não é afiliado a thexaero. "
            "Algumas integrações do mod (World Map, plugins de teleporte, jogadores seguidos) "
            "não estão disponíveis; o teleporte usa comandos de chat."
        ),
        "minimap.about.footer": (
            "Mod original por thexaero. Traduções originais sob CC0 1.0 (domínio público)."
        ),
        "minimap.about.openLink": "Página no CurseForge",
        "minimap.about.openLink.tooltip": "Abrir a página original do Xaero's Minimap no CurseForge",
        "minimap.gui.about": "Acerca",
        "minimap.gui.settingsTitle": "Definições do Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "O End",
        "minimap.gui.dimension.unknown": "Dimensão Desconhecida",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "nl_NL": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Over Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap van thexaero, native geporteerd naar Eaglercraft 1.8.8. "
            "Het draait direct in de client, zonder Forge-mod of externe kaartbestanden."
        ),
        "minimap.about.features": "Kaart & Radar",
        "minimap.about.features.body": (
            "Vierkante of draaiende ronde minikaart met terreindiepte en hellingen, biomkleuren, "
            "automatische grottenkaarten, chunkraster, slime-chunks, licht-overlay en een "
            "instelbare entiteitenradar. Kaarttegels worden in het geheugen en optioneel in "
            "het virtuele bestandssysteem van de browser opgeslagen."
        ),
        "minimap.about.keys": "Standaardtoetsen",
        "minimap.about.keys.body": (
            "Y opent deze instellingen. Houd Z ingedrukt om de minikaart te vergroten. I en O "
            "zoomen in en uit. B maakt een waypoint, Numpad + maakt er direct een (sluipen "
            "voor tijdelijk) en U opent de waypointlijst. Alle toetsen zijn aanpasbaar onder Besturing."
        ),
        "minimap.about.waypoints": "Waypoints & Onderwerelden",
        "minimap.about.waypoints.body": (
            "Waypoints verschijnen op de kaart en als lichtstralen in de wereld, met "
            "automatische sterfpunten en 1:8-conversie tussen Nether en Overworld. Singleplayer "
            "gebruikt één onderwereld; servers starten in een automatische onderwereld die "
            "splitst na een verre teleportatie. Ctrl+klik op Onderwereld beheert globale waypoints."
        ),
        "minimap.about.fairplay": "Fair-play & Serverregels",
        "minimap.about.fairplay.body": (
            "Servers kunnen functies beperken met Xaero fair-playcodes in de chat: fair-play "
            "schakelt radar en grotten buiten de Nether uit, en no-minimap verbergt de hele "
            "minikaart. Veilige modus past dezelfde limieten vrijwillig op jezelf toe."
        ),
        "minimap.about.port": "Over deze port",
        "minimap.about.port.body": (
            "Een native Java-port voor Eaglercraft 1.8.8 (TeaVM en desktop-LWJGL), geïnspireerd "
            "op Xaero's Minimap voor Minecraft 1.8.8. Niet gelieerd aan thexaero. Sommige "
            "mod-integraties (World Map, teleport-plugins, gevolgde spelers) ontbreken; "
            "teleporteren gebruikt chatcommando's."
        ),
        "minimap.about.footer": (
            "Originele mod door thexaero. Originele vertalingen onder CC0 1.0 (publiek domein)."
        ),
        "minimap.about.openLink": "CurseForge-pagina",
        "minimap.about.openLink.tooltip": "Open de originele Xaero's Minimap-pagina op CurseForge",
        "minimap.gui.about": "Over",
        "minimap.gui.settingsTitle": "Xaero's Minimap-instellingen",
        "minimap.gui.optionsButton": "Minikaart...",
        "minimap.gui.videoSettingsEntry": "Minikaart...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "De End",
        "minimap.gui.dimension.unknown": "Onbekende dimensie",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "pl_PL": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap autorstwa thexaero, przeniesiona natywnie do Eaglercraft 1.8.8. "
            "Działa bezpośrednio w kliencie, bez moda Forge i zewnętrznych plików mapy."
        ),
        "minimap.about.features": "Mapa i radar",
        "minimap.about.features.body": (
            "Kwadratowa lub obracająca się okrągła minimapa z głębią terenu i zboczami, "
            "kolorami biomów, automatycznymi mapami jaskiń, siatką chunków, chunkami slime'ów, "
            "nakładką światła i konfigurowalnym radarem istot. Kafelki mapy są trzymane w "
            "pamięci podręcznej i opcjonalnie zapisywane w wirtualnym systemie plików przeglądarki."
        ),
        "minimap.about.keys": "Domyślne klawisze",
        "minimap.about.keys.body": (
            "Y otwiera te ustawienia. Przytrzymaj Z, aby powiększyć minimapę. I i O przybliżają "
            "i oddalają. B tworzy punkt nawigacyjny, Numpad + tworzy go natychmiast (skradając "
            "się – tymczasowy), a U otwiera listę. Wszystkie klawisze zmienisz w Sterowaniu."
        ),
        "minimap.about.waypoints": "Punkty nawigacyjne i podświaty",
        "minimap.about.waypoints.body": (
            "Punkty widoczne są na mapie i jako wiązki światła w świecie, z automatycznymi "
            "punktami śmierci i przeliczaniem 1:8 Nether/Overworld. Gra jednoosobowa używa "
            "jednego podświata; serwery zaczynają w automatycznym, który dzieli się po "
            "dalekiej teleportacji. Ctrl+klik na Podświat zarządza punktami globalnymi."
        ),
        "minimap.about.fairplay": "Fair-play i zasady serwera",
        "minimap.about.fairplay.body": (
            "Serwery mogą ograniczać funkcje kodami fair-play Xaero na czacie: fair-play "
            "wyłącza radar i jaskinie poza Netherem, a no-minimap całkowicie ukrywa minimapę. "
            "Tryb bezpieczny samodzielnie nakłada te same ograniczenia."
        ),
        "minimap.about.port": "O tym porcie",
        "minimap.about.port.body": (
            "Natywny port Java dla Eaglercraft 1.8.8 (TeaVM i LWJGL na komputery), inspirowany "
            "Xaero's Minimap dla Minecraft 1.8.8. Nie jest powiązany z thexaero. Niektóre "
            "integracje moda (World Map, wtyczki teleportacji, śledzeni gracze) są "
            "niedostępne; teleportacja używa poleceń czatu."
        ),
        "minimap.about.footer": (
            "Oryginalny mod: thexaero. Oryginalne tłumaczenia na licencji CC0 1.0."
        ),
        "minimap.about.openLink": "Strona CurseForge",
        "minimap.about.openLink.tooltip": "Otwórz oryginalną stronę Xaero's Minimap na CurseForge",
        "minimap.gui.about": "Informacje",
        "minimap.gui.settingsTitle": "Ustawienia Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Nieznany wymiar",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "ru_RU": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "О Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap от thexaero, нативно портированная на Eaglercraft 1.8.8. "
            "Работает прямо в клиенте без мода Forge и внешних файлов карты."
        ),
        "minimap.about.features": "Карта и радар",
        "minimap.about.features.body": (
            "Квадратная или вращающаяся круглая миникарта с глубиной рельефа и склонами, "
            "цветами биомов, автоматическими картами пещер, сеткой чанков, чанками слизней, "
            "оверлеем освещения и настраиваемым радаром сущностей. Тайлы кэшируются в памяти "
            "и могут сохраняться в виртуальной файловой системе браузера."
        ),
        "minimap.about.keys": "Клавиши по умолчанию",
        "minimap.about.keys.body": (
            "Y открывает настройки. Удерживайте Z, чтобы увеличить миникарту. I и O меняют "
            "масштаб. B создаёт точку, Numpad + — мгновенно (крадучись — временную), а U "
            "открывает список точек. Все клавиши меняются в Управлении → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Точки и подмиры",
        "minimap.about.waypoints.body": (
            "Точки видны на карте и как лучи света в мире, с автоматическими точками смерти "
            "и пересчётом 1:8 между Незером и Верхним миром. Одиночная игра использует один "
            "подмир; серверы начинают с автоматического, который делится после дальнего "
            "телепорта. Ctrl+клик по Подмиру управляет глобальными точками."
        ),
        "minimap.about.fairplay": "Честная игра и правила сервера",
        "minimap.about.fairplay.body": (
            "Серверы могут ограничивать функции кодами fair-play Xaero в чате: fair-play "
            "отключает радар и пещеры вне Незера, а no-minimap полностью скрывает карту. "
            "Безопасный режим применяет те же ограничения по вашей инициативе."
        ),
        "minimap.about.port": "Об этом порте",
        "minimap.about.port.body": (
            "Нативный порт на Java для Eaglercraft 1.8.8 (TeaVM и LWJGL для ПК), вдохновлённый "
            "Xaero's Minimap для Minecraft 1.8.8. Не связан с thexaero. Некоторые интеграции "
            "мода (World Map, серверные плагины телепортации, отслеживаемые игроки) "
            "недоступны; телепортация использует команды чата."
        ),
        "minimap.about.footer": (
            "Оригинальный мод: thexaero. Оригинальные переводы под лицензией CC0 1.0."
        ),
        "minimap.about.openLink": "Страница CurseForge",
        "minimap.about.openLink.tooltip": "Открыть оригинальную страницу Xaero's Minimap на CurseForge",
        "minimap.gui.about": "О моде",
        "minimap.gui.settingsTitle": "Настройки Xaero's Minimap",
        "minimap.gui.optionsButton": "Миникарта...",
        "minimap.gui.videoSettingsEntry": "Миникарта...",
        "minimap.gui.dimension.overworld": "Верхний мир",
        "minimap.gui.dimension.nether": "Незер",
        "minimap.gui.dimension.end": "Энд",
        "minimap.gui.dimension.unknown": "Неизвестное измерение",
        "minimap.gui.subworld.auto": "Авто",
        "minimap.gui.subworld.spawn": "Спавн",
    },
    "uk_UA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Про Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap від thexaero, нативно портована на Eaglercraft 1.8.8. "
            "Працює прямо в клієнті без мода Forge і зовнішніх файлів карти."
        ),
        "minimap.about.features": "Карта і радар",
        "minimap.about.features.body": (
            "Квадратна або кругла мінікарта, що обертається, з глибиною рельєфу й схилами, "
            "кольорами біомів, автоматичними мапами печер, сіткою чанків, чанками слимаків, "
            "шаром освітлення та налаштовуваним радаром істот. Тайли кешуються в пам'яті й "
            "можуть зберігатися у віртуальній файловій системі браузера."
        ),
        "minimap.about.keys": "Клавіші за замовчуванням",
        "minimap.about.keys.body": (
            "Y відкриває ці налаштування. Утримуйте Z, щоб збільшити мінікарту. I та O "
            "змінюють масштаб. B створює точку, Numpad + — миттєво (присідаючи — тимчасову), "
            "а U відкриває список. Усі клавіші можна змінити в Керуванні → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Точки та підсвіти",
        "minimap.about.waypoints.body": (
            "Точки видно на карті та як промені світла у світі, з автоматичними точками "
            "смерті й перерахунком 1:8 між Незером і Верхнім світом. Одиночна гра має один "
            "підсвіт; сервери починають з автоматичного, що ділиться після далекого "
            "телепорту. Ctrl+клік по Підсвіту керує глобальними точками."
        ),
        "minimap.about.fairplay": "Чесна гра та правила сервера",
        "minimap.about.fairplay.body": (
            "Сервери можуть обмежувати функції кодами fair-play Xaero в чаті: fair-play "
            "вимикає радар і печери поза Незером, а no-minimap повністю ховає мінікарту. "
            "Безпечний режим застосовує ті самі обмеження за вашим бажанням."
        ),
        "minimap.about.port": "Про цей порт",
        "minimap.about.port.body": (
            "Нативний порт на Java для Eaglercraft 1.8.8 (TeaVM і LWJGL для ПК), натхненний "
            "Xaero's Minimap для Minecraft 1.8.8. Не пов'язаний із thexaero. Деякі інтеграції "
            "мода (World Map, плагіни телепортації, відстежувані гравці) недоступні; "
            "телепортація використовує команди чату."
        ),
        "minimap.about.footer": (
            "Оригінальний мод: thexaero. Оригінальні переклади під ліцензією CC0 1.0."
        ),
        "minimap.about.openLink": "Сторінка CurseForge",
        "minimap.about.openLink.tooltip": "Відкрити оригінальну сторінку Xaero's Minimap на CurseForge",
        "minimap.gui.about": "Про мод",
        "minimap.gui.settingsTitle": "Налаштування Xaero's Minimap",
        "minimap.gui.optionsButton": "Мінікарта...",
        "minimap.gui.videoSettingsEntry": "Мінікарта...",
        "minimap.gui.dimension.overworld": "Верхній світ",
        "minimap.gui.dimension.nether": "Незер",
        "minimap.gui.dimension.end": "Енд",
        "minimap.gui.dimension.unknown": "Невідомий вимір",
        "minimap.gui.subworld.auto": "Авто",
        "minimap.gui.subworld.spawn": "Спавн",
    },
}


def _variant(base, **overrides):
    out = dict(ABOUT_I18N[base])
    for k, v in overrides.items():
        out[k.replace("__", ".")] = v
    return out


ABOUT_I18N["fr_CA"] = _variant(
    "fr_FR",
    minimap__about__keys__body=(
        "Y ouvre ces paramètres. Maintenez Z pour agrandir la minicarte. I et O gèrent le "
        "zoom. B crée un repère, Pavé num. + en crée un sur-le-champ (accroupi pour un "
        "repère temporaire) et U ouvre la liste. Toutes les touches se changent dans Contrôles."
    ),
)
_ABOUT_ES_LATAM = _variant(
    "es_ES",
    minimap__about__port__body=(
        "Port nativo en Java para Eaglercraft 1.8.8 (TeaVM y LWJGL de computadora), inspirado "
        "en Xaero's Minimap para Minecraft 1.8.8. No está afiliado a thexaero. Algunas "
        "integraciones del mod (World Map, plugins de teletransporte, jugadores rastreados) "
        "no están disponibles; el teletransporte usa comandos del chat."
    ),
)
ABOUT_I18N["es_MX"] = dict(_ABOUT_ES_LATAM)
ABOUT_I18N["es_AR"] = _variant(
    "es_ES",
    minimap__about__keys__body=(
        "Y abre estos ajustes. Mantené Z para ampliar el minimapa. I y O acercan y alejan. "
        "B crea un waypoint, + del teclado numérico lo crea al instante (agachado para uno "
        "temporal) y U abre la lista. Todas las teclas se pueden cambiar en Controles."
    ),
)
ABOUT_I18N["es_UY"] = dict(ABOUT_I18N["es_AR"])
ABOUT_I18N["es_VE"] = dict(_ABOUT_ES_LATAM)

ABOUT_I18N.update({
    "cs_CZ": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap od thexaero, nativně portovaná do Eaglercraft 1.8.8. "
            "Běží přímo v klientovi bez modu Forge a externích souborů mapy."
        ),
        "minimap.about.features": "Mapa a radar",
        "minimap.about.features.body": (
            "Čtvercová nebo otáčivá kulatá minimapa s hloubkou terénu a svahy, barvami biomů, "
            "automatickými mapami jeskyní, mřížkou chunků, slime chunky, překryvem osvětlení "
            "a nastavitelným radarem entit. Dlaždice se ukládají do mezipaměti a volitelně do "
            "virtuálního souborového systému prohlížeče."
        ),
        "minimap.about.keys": "Výchozí klávesy",
        "minimap.about.keys.body": (
            "Y otevře tato nastavení. Podržením Z minimapu zvětšíte. I a O přibližují a "
            "oddalují. B vytvoří bod, Numpad + jej vytvoří okamžitě (při plížení dočasný) "
            "a U otevře seznam bodů. Všechny klávesy lze změnit v Ovládání."
        ),
        "minimap.about.waypoints": "Body a podsvěty",
        "minimap.about.waypoints.body": (
            "Body se zobrazují na mapě i jako světelné paprsky ve světě, s automatickými body "
            "smrti a přepočtem 1:8 mezi Netherem a Overworldem. Hra jednoho hráče má jeden "
            "podsvět; servery začínají v automatickém, který se po vzdáleném teleportu rozdělí. "
            "Ctrl+klik na Podsvět spravuje globální body."
        ),
        "minimap.about.fairplay": "Fair-play a pravidla serveru",
        "minimap.about.fairplay.body": (
            "Servery mohou funkce omezit kódy fair-play Xaero v chatu: fair-play vypne radar "
            "a jeskyně mimo Nether, no-minimap skryje celou minimapu. Bezpečný režim uplatní "
            "stejná omezení dobrovolně."
        ),
        "minimap.about.port": "O tomto portu",
        "minimap.about.port.body": (
            "Nativní port v Javě pro Eaglercraft 1.8.8 (TeaVM a LWJGL pro PC), inspirovaný "
            "Xaero's Minimap pro Minecraft 1.8.8. Není spojen s thexaero. Některé integrace "
            "modu (World Map, teleportační pluginy, sledovaní hráči) nejsou k dispozici; "
            "teleport používá příkazy chatu."
        ),
        "minimap.about.footer": "Původní mod: thexaero. Původní překlady pod CC0 1.0.",
        "minimap.about.openLink": "Stránka CurseForge",
        "minimap.about.openLink.tooltip": "Otevřít původní stránku Xaero's Minimap na CurseForge",
        "minimap.gui.about": "O modu",
        "minimap.gui.settingsTitle": "Nastavení Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Neznámá dimenze",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "sk_SK": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap od thexaero, natívne portovaná do Eaglercraft 1.8.8. "
            "Beží priamo v klientovi bez modu Forge a externých súborov mapy."
        ),
        "minimap.about.features": "Mapa a radar",
        "minimap.about.features.body": (
            "Štvorcová alebo otáčavá okrúhla minimapa s hĺbkou terénu a svahmi, farbami biómov, "
            "automatickými mapami jaskýň, mriežkou chunkov, slime chunkmi, prekryvom osvetlenia "
            "a nastaviteľným radarom entít. Dlaždice sa ukladajú do vyrovnávacej pamäte a "
            "voliteľne do virtuálneho súborového systému prehliadača."
        ),
        "minimap.about.keys": "Predvolené klávesy",
        "minimap.about.keys.body": (
            "Y otvorí tieto nastavenia. Podržaním Z minimapu zväčšíte. I a O približujú a "
            "vzďaľujú. B vytvorí bod, Numpad + ho vytvorí okamžite (pri plížení dočasný) "
            "a U otvorí zoznam bodov. Všetky klávesy sa dajú zmeniť v Ovládaní."
        ),
        "minimap.about.waypoints": "Body a podsvety",
        "minimap.about.waypoints.body": (
            "Body sa zobrazujú na mape aj ako svetelné lúče vo svete, s automatickými bodmi "
            "smrti a prepočtom 1:8 medzi Netherom a Overworldom. Hra jedného hráča má jeden "
            "podsvet; servery začínajú v automatickom, ktorý sa po vzdialenom teleporte rozdelí. "
            "Ctrl+klik na Podsvet spravuje globálne body."
        ),
        "minimap.about.fairplay": "Fair-play a pravidlá servera",
        "minimap.about.fairplay.body": (
            "Servery môžu funkcie obmedziť kódmi fair-play Xaero v chate: fair-play vypne "
            "radar a jaskyne mimo Netheru, no-minimap skryje celú minimapu. Bezpečný režim "
            "uplatní rovnaké obmedzenia dobrovoľne."
        ),
        "minimap.about.port": "O tomto porte",
        "minimap.about.port.body": (
            "Natívny port v Jave pre Eaglercraft 1.8.8 (TeaVM a LWJGL pre PC), inšpirovaný "
            "Xaero's Minimap pre Minecraft 1.8.8. Nie je spojený s thexaero. Niektoré integrácie "
            "modu (World Map, teleportačné pluginy, sledovaní hráči) nie sú k dispozícii; "
            "teleport používa príkazy chatu."
        ),
        "minimap.about.footer": "Pôvodný mod: thexaero. Pôvodné preklady pod CC0 1.0.",
        "minimap.about.openLink": "Stránka CurseForge",
        "minimap.about.openLink.tooltip": "Otvoriť pôvodnú stránku Xaero's Minimap na CurseForge",
        "minimap.gui.about": "O mode",
        "minimap.gui.settingsTitle": "Nastavenia Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Neznámy rozmer",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "sl_SI": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap avtorja thexaero, izvorno prenesena v Eaglercraft 1.8.8. "
            "Deluje neposredno v odjemalcu brez moda Forge in zunanjih datotek zemljevida."
        ),
        "minimap.about.features": "Zemljevid in radar",
        "minimap.about.features.body": (
            "Kvadratni ali vrteči se okrogli mini zemljevid z globino terena in pobočji, "
            "barvami biomov, samodejnimi zemljevidi jam, mrežo koščkov, koščki sluzi, prekrivom "
            "osvetlitve in nastavljivim radarjem bitij. Ploščice se shranjujejo v predpomnilnik "
            "in po želji v navidezni datotečni sistem brskalnika."
        ),
        "minimap.about.keys": "Privzete tipke",
        "minimap.about.keys.body": (
            "Y odpre te nastavitve. Držite Z za povečavo zemljevida. I in O približata in "
            "oddaljita. B ustvari točko, Numpad + jo ustvari takoj (pri plazenju začasno), "
            "U pa odpre seznam. Vse tipke lahko spremenite v Nadzorih."
        ),
        "minimap.about.waypoints": "Točke in podsvetovi",
        "minimap.about.waypoints.body": (
            "Točke so vidne na zemljevidu in kot svetlobni žarki v svetu, s samodejnimi "
            "točkami smrti in pretvorbo 1:8 med Netherjem in Overworldom. En igralec uporablja "
            "en podsvet; strežniki začnejo v samodejnem, ki se po daljnem teleportu razdeli. "
            "Ctrl+klik na Podsvet upravlja globalne točke."
        ),
        "minimap.about.fairplay": "Fair-play in pravila strežnika",
        "minimap.about.fairplay.body": (
            "Strežniki lahko funkcije omejijo s kodami fair-play Xaero v klepetu: fair-play "
            "onemogoči radar in jame zunaj Netherja, no-minimap pa popolnoma skrije zemljevid. "
            "Varni način samodejno uveljavi enake omejitve."
        ),
        "minimap.about.port": "O tej različici",
        "minimap.about.port.body": (
            "Izvorni prenos v Javi za Eaglercraft 1.8.8 (TeaVM in LWJGL za računalnike), "
            "navdihnjen z Xaero's Minimap za Minecraft 1.8.8. Ni povezan z thexaero. Nekatere "
            "integracije moda (World Map, vtičniki za teleport, sledeni igralci) niso na voljo; "
            "teleport uporablja ukaze klepeta."
        ),
        "minimap.about.footer": "Izvirni mod: thexaero. Izvirni prevodi pod CC0 1.0.",
        "minimap.about.openLink": "Stran CurseForge",
        "minimap.about.openLink.tooltip": "Odpri izvirno stran Xaero's Minimap na CurseForge",
        "minimap.gui.about": "O modu",
        "minimap.gui.settingsTitle": "Nastavitve Xaero's Minimap",
        "minimap.gui.optionsButton": "Zemljevid...",
        "minimap.gui.videoSettingsEntry": "Zemljevid...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Neznana dimenzija",
        "minimap.gui.subworld.auto": "Samodejno",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "hr_HR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap autora thexaero, izvorno prenesen na Eaglercraft 1.8.8. "
            "Radi izravno u klijentu bez Forge moda i vanjskih datoteka karte."
        ),
        "minimap.about.features": "Karta i radar",
        "minimap.about.features.body": (
            "Kvadratna ili rotirajuća okrugla minikarta s dubinom terena i padinama, bojama "
            "bioma, automatskim kartama špilja, mrežom chunkova, slime chunkovima, slojem "
            "osvjetljenja i podesivim radarom entiteta. Pločice se spremaju u predmemoriju i "
            "po želji u virtualni datotečni sustav preglednika."
        ),
        "minimap.about.keys": "Zadane tipke",
        "minimap.about.keys.body": (
            "Y otvara ove postavke. Držite Z za povećanje minikarte. I i O zumiraju. B stvara "
            "putnu točku, Numpad + odmah (čučanjem privremenu), a U otvara popis. Sve tipke "
            "mijenjate u Kontrolama → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Putne točke i podsvjetovi",
        "minimap.about.waypoints.body": (
            "Točke su vidljive na karti i kao svjetlosne zrake u svijetu, s automatskim "
            "točkama smrti i pretvorbom 1:8 između Nethera i Overworlda. Jedan igrač koristi "
            "jedan podsvijet; poslužitelji počinju u automatskom koji se dijeli nakon dalekog "
            "teleporta. Ctrl+klik na Podsvijet upravlja globalnim točkama."
        ),
        "minimap.about.fairplay": "Fair-play i pravila poslužitelja",
        "minimap.about.fairplay.body": (
            "Poslužitelji mogu ograničiti značajke Xaero fair-play kodovima u chatu: fair-play "
            "isključuje radar i špilje izvan Nethera, a no-minimap potpuno skriva kartu. "
            "Siguran način sam primjenjuje ista ograničenja."
        ),
        "minimap.about.port": "O ovom prijenosu",
        "minimap.about.port.body": (
            "Izvorni Java prijenos za Eaglercraft 1.8.8 (TeaVM i LWJGL za računala), nadahnut "
            "Xaero's Minimap za Minecraft 1.8.8. Nije povezan s thexaero. Neke integracije "
            "moda (World Map, dodaci za teleport, praćeni igrači) nisu dostupne; teleport "
            "koristi naredbe chata."
        ),
        "minimap.about.footer": "Izvorni mod: thexaero. Izvorni prijevodi pod CC0 1.0.",
        "minimap.about.openLink": "Stranica CurseForge",
        "minimap.about.openLink.tooltip": "Otvori izvornu stranicu Xaero's Minimap na CurseForge",
        "minimap.gui.about": "O modu",
        "minimap.gui.settingsTitle": "Postavke Xaero's Minimap",
        "minimap.gui.optionsButton": "Minikarta...",
        "minimap.gui.videoSettingsEntry": "Minikarta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Nepoznata dimenzija",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "sr_SP": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "O Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap autora thexaero, izvorno prenet na Eaglercraft 1.8.8. "
            "Radi direktno u klijentu bez Forge moda i spoljnih datoteka mape."
        ),
        "minimap.about.features": "Mapa i radar",
        "minimap.about.features.body": (
            "Kvadratna ili rotirajuća okrugla minimapa sa dubinom terena i padinama, bojama "
            "bioma, automatskim mapama pećina, mrežom čankova, slajm čankovima, slojem "
            "osvetljenja i podesivim radarom entiteta. Pločice se čuvaju u memoriji i po "
            "želji u virtuelnom sistemu datoteka pregledača."
        ),
        "minimap.about.keys": "Podrazumevani tasteri",
        "minimap.about.keys.body": (
            "Y otvara ova podešavanja. Držite Z za uvećanje minimape. I i O zumiraju. B pravi "
            "putnu tačku, Numpad + odmah (čučanjem privremenu), a U otvara listu. Sve tastere "
            "možete promeniti u Kontrolama."
        ),
        "minimap.about.waypoints": "Putne tačke i podsvetovi",
        "minimap.about.waypoints.body": (
            "Tačke su vidljive na mapi i kao svetlosni zraci u svetu, sa automatskim tačkama "
            "smrti i konverzijom 1:8 između Nedera i Overworlda. Jedan igrač koristi jedan "
            "podsvet; serveri počinju u automatskom koji se deli posle dalekog teleporta. "
            "Ctrl+klik na Podsvet upravlja globalnim tačkama."
        ),
        "minimap.about.fairplay": "Fair-play i pravila servera",
        "minimap.about.fairplay.body": (
            "Serveri mogu ograničiti funkcije Xaero fair-play kodovima u četu: fair-play "
            "isključuje radar i pećine van Nedera, a no-minimap potpuno skriva mapu. "
            "Bezbedan režim sam primenjuje ista ograničenja."
        ),
        "minimap.about.port": "O ovom portu",
        "minimap.about.port.body": (
            "Izvorni Java port za Eaglercraft 1.8.8 (TeaVM i LWJGL za računare), inspirisan "
            "Xaero's Minimap za Minecraft 1.8.8. Nije povezan sa thexaero. Neke integracije "
            "moda (World Map, dodaci za teleport, praćeni igrači) nisu dostupne; teleport "
            "koristi komande četa."
        ),
        "minimap.about.footer": "Izvorni mod: thexaero. Izvorni prevodi pod CC0 1.0.",
        "minimap.about.openLink": "Stranica CurseForge",
        "minimap.about.openLink.tooltip": "Otvori izvornu stranicu Xaero's Minimap na CurseForge",
        "minimap.gui.about": "O modu",
        "minimap.gui.settingsTitle": "Podešavanja Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Neder",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Nepoznata dimenzija",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spavn",
    },
    "bg_BG": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "За Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap от thexaero, пренесена нативно за Eaglercraft 1.8.8. "
            "Работи директно в клиента без мод Forge и външни файлове на картата."
        ),
        "minimap.about.features": "Карта и радар",
        "minimap.about.features.body": (
            "Квадратна или въртяща се кръгла мини карта с дълбочина на терена и склонове, "
            "цветове на биомите, автоматични карти на пещери, мрежа от чънкове, слайм чънкове, "
            "слой за осветление и настройваем радар за същества. Плочките се кешират в паметта "
            "и по желание във виртуалната файлова система на браузъра."
        ),
        "minimap.about.keys": "Клавиши по подразбиране",
        "minimap.about.keys.body": (
            "Y отваря тези настройки. Задръжте Z за увеличаване. I и O сменят мащаба. B "
            "създава точка, Numpad + — веднага (крадейки се — временна), а U отваря списъка. "
            "Всички клавиши се сменят в Контроли."
        ),
        "minimap.about.waypoints": "Точки и подсветове",
        "minimap.about.waypoints.body": (
            "Точките се виждат на картата и като светлинни лъчи в света, с автоматични точки "
            "на смърт и преобразуване 1:8 между Недър и Overworld. Самостоятелната игра "
            "използва един подсвят; сървърите започват с автоматичен, който се разделя след "
            "далечен телепорт. Ctrl+щракване върху Подсвят управлява глобалните точки."
        ),
        "minimap.about.fairplay": "Честна игра и правила на сървъра",
        "minimap.about.fairplay.body": (
            "Сървърите могат да ограничават функции с кодовете fair-play на Xaero в чата: "
            "fair-play изключва радара и пещерите извън Недър, а no-minimap скрива картата "
            "изцяло. Безопасният режим прилага същите ограничения сам."
        ),
        "minimap.about.port": "За този порт",
        "minimap.about.port.body": (
            "Нативен Java порт за Eaglercraft 1.8.8 (TeaVM и LWJGL за компютър), вдъхновен от "
            "Xaero's Minimap за Minecraft 1.8.8. Не е свързан с thexaero. Някои интеграции "
            "на мода (World Map, плъгини за телепорт, следени играчи) липсват; телепортът "
            "използва команди в чата."
        ),
        "minimap.about.footer": "Оригинален мод: thexaero. Оригинални преводи под CC0 1.0.",
        "minimap.about.openLink": "Страница CurseForge",
        "minimap.about.openLink.tooltip": "Отваря оригиналната страница на Xaero's Minimap в CurseForge",
        "minimap.gui.about": "За мода",
        "minimap.gui.settingsTitle": "Настройки на Xaero's Minimap",
        "minimap.gui.optionsButton": "Мини карта...",
        "minimap.gui.videoSettingsEntry": "Мини карта...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Недър",
        "minimap.gui.dimension.end": "Енд",
        "minimap.gui.dimension.unknown": "Неизвестно измерение",
        "minimap.gui.subworld.auto": "Авто",
        "minimap.gui.subworld.spawn": "Спавн",
    },
    "ro_RO": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Despre Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portată nativ pe Eaglercraft 1.8.8. "
            "Rulează direct în client, fără mod Forge sau fișiere de hartă externe."
        ),
        "minimap.about.features": "Hartă și radar",
        "minimap.about.features.body": (
            "Minihartă pătrată sau circulară rotativă cu adâncimea terenului și pantele, "
            "culorile biomurilor, hărți automate ale peșterilor, grilă de chunk-uri, chunk-uri "
            "de slime, suprapunere de lumină și radar configurabil pentru entități. "
            "Dalele sunt păstrate în cache și opțional în sistemul de fișiere virtual al browserului."
        ),
        "minimap.about.keys": "Taste implicite",
        "minimap.about.keys.body": (
            "Y deschide aceste setări. Ține apăsat Z pentru a mări miniharta. I și O controlează "
            "zoomul. B creează un punct, Numpad + îl creează instant (stând ghemuit pentru unul "
            "temporar), iar U deschide lista. Toate tastele pot fi schimbate în Comenzi."
        ),
        "minimap.about.waypoints": "Puncte și sublumi",
        "minimap.about.waypoints.body": (
            "Punctele apar pe hartă și ca raze de lumină în lume, cu puncte automate de moarte "
            "și conversie 1:8 între Nether și Overworld. Singleplayer folosește o singură "
            "sublume; serverele pornesc într-una automată care se împarte după teleportări "
            "îndepărtate. Ctrl+clic pe Sublume gestionează punctele globale."
        ),
        "minimap.about.fairplay": "Fair-play și regulile serverului",
        "minimap.about.fairplay.body": (
            "Serverele pot restricționa funcții cu codurile fair-play Xaero în chat: fair-play "
            "dezactivează radarul și peșterile în afara Netherului, iar no-minimap ascunde "
            "complet harta. Modul sigur aplică singur aceleași limite."
        ),
        "minimap.about.port": "Despre acest port",
        "minimap.about.port.body": (
            "Un port Java nativ pentru Eaglercraft 1.8.8 (TeaVM și LWJGL desktop), inspirat de "
            "Xaero's Minimap pentru Minecraft 1.8.8. Nu este afiliat cu thexaero. Unele "
            "integrări ale modului (World Map, pluginuri de teleportare, jucători urmăriți) "
            "lipsesc; teleportarea folosește comenzi din chat."
        ),
        "minimap.about.footer": "Mod original de thexaero. Traduceri originale sub CC0 1.0.",
        "minimap.about.openLink": "Pagina CurseForge",
        "minimap.about.openLink.tooltip": "Deschide pagina originală Xaero's Minimap pe CurseForge",
        "minimap.gui.about": "Despre",
        "minimap.gui.settingsTitle": "Setări Xaero's Minimap",
        "minimap.gui.optionsButton": "Minihartă...",
        "minimap.gui.videoSettingsEntry": "Minihartă...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Dimensiune necunoscută",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "hu_HU": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "A Xaero's Minimap névjegye",
        "minimap.about.intro": (
            "A thexaero Xaero's Minimap modja, natívan portolva Eaglercraft 1.8.8-ra. "
            "Közvetlenül a kliensben fut, Forge mod vagy külső térképfájl nélkül."
        ),
        "minimap.about.features": "Térkép és radar",
        "minimap.about.features.body": (
            "Négyzet alakú vagy forgó kör alakú kistérkép terepmélységgel és lejtőkkel, "
            "biomszínekkel, automatikus barlangtérképekkel, chunk-ráccsal, nyálkás "
            "chunkokkal, fényerő-réteggel és testreszabható entitásradarral. A csempék "
            "memóriában tárolódnak, és opcionálisan a böngésző virtuális fájlrendszerébe menthetők."
        ),
        "minimap.about.keys": "Alapértelmezett billentyűk",
        "minimap.about.keys.body": (
            "Y megnyitja ezeket a beállításokat. Z nyomva tartása nagyítja a kistérképet. "
            "I és O a nagyítás. B új pontot hoz létre, Numpad + azonnal (guggolva ideiglenest), "
            "U pedig megnyitja a listát. Minden billentyű átköthető a Vezérlés menüben."
        ),
        "minimap.about.waypoints": "Útpontok és alvilágok",
        "minimap.about.waypoints.body": (
            "A pontok látszanak a térképen és fénysugarakként a világban, automatikus "
            "halálpontokkal és 1:8-as Nether/Overworld átszámítással. Egyjátékos módban egy "
            "alvilág van; a szerverek automatikus alvilággal indulnak, amely távoli "
            "teleportáláskor szétválik. Ctrl+kattintás az Alvilágon kezeli a globális pontokat."
        ),
        "minimap.about.fairplay": "Fair-play és szerver szabályok",
        "minimap.about.fairplay.body": (
            "A szerverek Xaero fair-play kódokkal korlátozhatnak funkciókat a chatben: a "
            "fair-play kikapcsolja a radart és a Netheren kívüli barlangokat, a no-minimap "
            "pedig teljesen elrejti a térképet. A biztonságos mód önként alkalmazza ugyanezeket."
        ),
        "minimap.about.port": "Erről a portról",
        "minimap.about.port.body": (
            "Natív Java port Eaglercraft 1.8.8-hoz (TeaVM és asztali LWJGL), a Minecraft "
            "1.8.8-as Xaero's Minimap ihletésére. Nem áll kapcsolatban thexaeroval. Néhány "
            "modintegráció (World Map, teleport bővítmények, követett játékosok) nem érhető "
            "el; a teleportálás chat parancsokat használ."
        ),
        "minimap.about.footer": "Eredeti mod: thexaero. Eredeti fordítások CC0 1.0 alatt.",
        "minimap.about.openLink": "CurseForge oldal",
        "minimap.about.openLink.tooltip": "Az eredeti Xaero's Minimap CurseForge oldal megnyitása",
        "minimap.gui.about": "Névjegy",
        "minimap.gui.settingsTitle": "Xaero's Minimap beállítások",
        "minimap.gui.optionsButton": "Kistérkép...",
        "minimap.gui.videoSettingsEntry": "Kistérkép...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Ismeretlen dimenzió",
        "minimap.gui.subworld.auto": "Automatikus",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "el_GR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Σχετικά με το Xaero's Minimap",
        "minimap.about.intro": (
            "Το Xaero's Minimap του thexaero, μεταφερμένο εγγενώς στο Eaglercraft 1.8.8. "
            "Τρέχει μέσα στον πελάτη χωρίς mod Forge ή εξωτερικά αρχεία χάρτη."
        ),
        "minimap.about.features": "Χάρτης και ραντάρ",
        "minimap.about.features.body": (
            "Τετράγωνος ή περιστρεφόμενος κυκλικός μικροχάρτης με βάθος εδάφους και πλαγιές, "
            "χρώματα βιομάτων, αυτόματους χάρτες σπηλαίων, πλέγμα chunks, chunks σλάιμ, "
            "επικάλυψη φωτός και ρυθμιζόμενο ραντάρ οντοτήτων. Τα πλακίδια αποθηκεύονται στην "
            "κρυφή μνήμη και προαιρετικά στο εικονικό σύστημα αρχείων του προγράμματος περιήγησης."
        ),
        "minimap.about.keys": "Προεπιλεγμένα πλήκτρα",
        "minimap.about.keys.body": (
            "Το Y ανοίγει αυτές τις ρυθμίσεις. Κρατήστε το Z για μεγέθυνση. Τα I και O "
            "ρυθμίζουν το ζουμ. Το B δημιουργεί σημείο, το Numpad + αμέσως (με σκύψιμο "
            "προσωρινό) και το U ανοίγει τη λίστα. Όλα τα πλήκτρα αλλάζουν στα Χειριστήρια."
        ),
        "minimap.about.waypoints": "Σημεία και υποκόσμοι",
        "minimap.about.waypoints.body": (
            "Τα σημεία εμφανίζονται στον χάρτη και ως δέσμες φωτός στον κόσμο, με αυτόματα "
            "σημεία θανάτου και μετατροπή 1:8 Nether/Overworld. Το singleplayer έχει έναν "
            "υποκόσμο· οι διακομιστές ξεκινούν σε αυτόματο που χωρίζει μετά από μακρινό "
            "τηλεμεταφορά. Ctrl+κλικ στον Υποκόσμο διαχειρίζεται τα καθολικά σημεία."
        ),
        "minimap.about.fairplay": "Fair-play και κανόνες διακομιστή",
        "minimap.about.fairplay.body": (
            "Οι διακομιστές μπορούν να περιορίσουν λειτουργίες με κωδικούς fair-play Xaero "
            "στη συνομιλία: το fair-play κλείνει ραντάρ και σπήλαια εκτός Nether, και το "
            "no-minimap κρύβει εντελώς τον χάρτη. Η ασφαλής λειτουργία εφαρμόζει τα ίδια όρια."
        ),
        "minimap.about.port": "Σχετικά με αυτή τη μεταφορά",
        "minimap.about.port.body": (
            "Εγγενής μεταφορά Java για Eaglercraft 1.8.8 (TeaVM και LWJGL υπολογιστή), "
            "εμπνευσμένη από το Xaero's Minimap για Minecraft 1.8.8. Δεν συνδέεται με τον "
            "thexaero. Ορισμένες ενσωματώσεις (World Map, πρόσθετα τηλεμεταφοράς, "
            "παρακολουθούμενοι παίκτες) δεν υπάρχουν· η τηλεμεταφορά χρησιμοποιεί εντολές συνομιλίας."
        ),
        "minimap.about.footer": "Αυθεντικό mod: thexaero. Αυθεντικές μεταφράσεις υπό CC0 1.0.",
        "minimap.about.openLink": "Σελίδα CurseForge",
        "minimap.about.openLink.tooltip": "Άνοιγμα της αυθεντικής σελίδας Xaero's Minimap στο CurseForge",
        "minimap.gui.about": "Σχετικά",
        "minimap.gui.settingsTitle": "Ρυθμίσεις Xaero's Minimap",
        "minimap.gui.optionsButton": "Μικροχάρτης...",
        "minimap.gui.videoSettingsEntry": "Μικροχάρτης...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Άγνωστη διάσταση",
        "minimap.gui.subworld.auto": "Αυτόματο",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "tr_TR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap Hakkında",
        "minimap.about.intro": (
            "thexaero tarafından geliştirilen Xaero's Minimap, Eaglercraft 1.8.8'e yerel "
            "olarak uyarlandı. Forge modu veya harici harita dosyası olmadan istemcide çalışır."
        ),
        "minimap.about.features": "Harita ve Radar",
        "minimap.about.features.body": (
            "Arazi derinliği ve yamaçlar, biyom renkleri, otomatik mağara haritaları, chunk "
            "ızgarası, slime chunk'ları, ışık katmanı ve yapılandırılabilir varlık radarı "
            "içeren kare veya dönen dairesel mini harita. Harita parçaları bellekte ve "
            "isteğe bağlı olarak tarayıcının sanal dosya sisteminde önbelleğe alınır."
        ),
        "minimap.about.keys": "Varsayılan Tuşlar",
        "minimap.about.keys.body": (
            "Y bu ayarları açar. Z tuşunu basılı tutmak haritayı büyütür. I ve O yakınlaştırıp "
            "uzaklaştırır. B yol noktası oluşturur, Numpad + anında oluşturur (eğilirken "
            "geçici) ve U listeyi açar. Tüm tuşlar Kontroller → Xaero's Minimap altından değiştirilebilir."
        ),
        "minimap.about.waypoints": "Yol Noktaları ve Alt Dünyalar",
        "minimap.about.waypoints.body": (
            "Yol noktaları haritada ve dünyada ışık hüzmeleri olarak görünür; otomatik ölüm "
            "noktaları ve Nether/Overworld 1:8 dönüşümü içerir. Tek oyunculu tek alt dünya "
            "kullanır; sunucular uzak ışınlanmalarda bölünen otomatik alt dünyayla başlar. "
            "Alt Dünya'ya Ctrl+tıklama küresel noktaları yönetir."
        ),
        "minimap.about.fairplay": "Fair-Play ve Sunucu Kuralları",
        "minimap.about.fairplay.body": (
            "Sunucular sohbetteki Xaero fair-play kodlarıyla özellikleri kısıtlayabilir: "
            "fair-play Nether dışında radarı ve mağaraları kapatır, no-minimap haritayı "
            "tamamen gizler. Güvenli Mod aynı sınırları kendi isteğinle uygular."
        ),
        "minimap.about.port": "Bu Uyarlamanın Hakkında",
        "minimap.about.port.body": (
            "Minecraft 1.8.8 için Xaero's Minimap'ten esinlenen, Eaglercraft 1.8.8 (TeaVM ve "
            "masaüstü LWJGL) için yerel Java uyarlamasıdır. thexaero ile bağlantılı değildir. "
            "Bazı mod entegrasyonları (World Map, ışınlanma eklentileri, izlenen oyuncular) "
            "yoktur; ışınlanma sohbet komutlarını kullanır."
        ),
        "minimap.about.footer": "Orijinal mod: thexaero. Orijinal çeviriler CC0 1.0 altındadır.",
        "minimap.about.openLink": "CurseForge Sayfası",
        "minimap.about.openLink.tooltip": "Orijinal Xaero's Minimap CurseForge sayfasını aç",
        "minimap.gui.about": "Hakkında",
        "minimap.gui.settingsTitle": "Xaero's Minimap Ayarları",
        "minimap.gui.optionsButton": "Mini Harita...",
        "minimap.gui.videoSettingsEntry": "Mini Harita...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Bilinmeyen Boyut",
        "minimap.gui.subworld.auto": "Otomatik",
        "minimap.gui.subworld.spawn": "Doğuş",
    },
    "da_DK": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Om Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap af thexaero, porteret nativt til Eaglercraft 1.8.8. "
            "Det kører direkte i klienten uden Forge-mod eller eksterne kortfiler."
        ),
        "minimap.about.features": "Kort og radar",
        "minimap.about.features.body": (
            "Firkantet eller roterende rundt minikort med terrændybde og skråninger, biomfarver, "
            "automatiske hulekort, chunk-gitter, slime-chunks, lys-overlay og indstillelig "
            "enhedsradar. Kortfliser gemmes i hukommelsen og valgfrit i browserens virtuelle filsystem."
        ),
        "minimap.about.keys": "Standardtaster",
        "minimap.about.keys.body": (
            "Y åbner disse indstillinger. Hold Z nede for at forstørre kortet. I og O zoomer "
            "ind og ud. B opretter et waypoint, Numpad + med det samme (snig dig for midlertidig), "
            "og U åbner listen. Alle taster kan ændres under Styring."
        ),
        "minimap.about.waypoints": "Waypoints og underverdener",
        "minimap.about.waypoints.body": (
            "Waypoints vises på kortet og som lysstråler i verdenen, med automatiske "
            "dødspunkter og 1:8-konvertering mellem Nether og Overworld. Singleplayer bruger "
            "én underverden; servere starter i en automatisk, der deler sig efter lange "
            "teleporteringer. Ctrl+klik på Underverden styrer globale waypoints."
        ),
        "minimap.about.fairplay": "Fair-play og serverregler",
        "minimap.about.fairplay.body": (
            "Servere kan begrænse funktioner med Xaero fair-play-koder i chatten: fair-play "
            "slår radar og huler uden for Nether fra, og no-minimap skjuler hele kortet. "
            "Sikker tilstand anvender selv de samme grænser."
        ),
        "minimap.about.port": "Om denne port",
        "minimap.about.port.body": (
            "En nativ Java-port til Eaglercraft 1.8.8 (TeaVM og desktop-LWJGL), inspireret af "
            "Xaero's Minimap til Minecraft 1.8.8. Ikke tilknyttet thexaero. Visse "
            "mod-integrationer (World Map, teleport-plugins, sporede spillere) mangler; "
            "teleportering bruger chatkommandoer."
        ),
        "minimap.about.footer": "Originalt mod af thexaero. Originale oversættelser under CC0 1.0.",
        "minimap.about.openLink": "CurseForge-side",
        "minimap.about.openLink.tooltip": "Åbn den originale Xaero's Minimap-side på CurseForge",
        "minimap.gui.about": "Om",
        "minimap.gui.settingsTitle": "Xaero's Minimap-indstillinger",
        "minimap.gui.optionsButton": "Minikort...",
        "minimap.gui.videoSettingsEntry": "Minikort...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Ukendt dimension",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "sv_SE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Om Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap av thexaero, nativt porterad till Eaglercraft 1.8.8. "
            "Den körs direkt i klienten utan Forge-mod eller externa kartfiler."
        ),
        "minimap.about.features": "Karta och radar",
        "minimap.about.features.body": (
            "Fyrkantig eller roterande rund minikarta med terrängdjup och sluttningar, "
            "biomfärger, automatiska grottkartor, chunk-rutnät, slime-chunks, ljuslager och "
            "konfigurerbar enhetsradar. Kartrutor sparas i minnet och valfritt i webbläsarens "
            "virtuella filsystem."
        ),
        "minimap.about.keys": "Standardtangenter",
        "minimap.about.keys.body": (
            "Y öppnar inställningarna. Håll Z för att förstora kartan. I och O zoomar in och "
            "ut. B skapar en vägpunkt, Numpad + direkt (smyg för tillfällig) och U öppnar "
            "listan. Alla tangenter kan ändras under Kontroller → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Vägpunkter och undervärldar",
        "minimap.about.waypoints.body": (
            "Vägpunkter syns på kartan och som ljusstrålar i världen, med automatiska "
            "dödspunkter och 1:8-omvandling mellan Nether och Overworld. Enspelarläge har en "
            "undervärld; servrar börjar i en automatisk som delas vid långa teleporteringar. "
            "Ctrl+klicka på Undervärld för globala vägpunkter."
        ),
        "minimap.about.fairplay": "Fair-play och serverregler",
        "minimap.about.fairplay.body": (
            "Servrar kan begränsa funktioner med Xaeros fair-play-koder i chatten: fair-play "
            "stänger av radar och grottor utanför Nether, och no-minimap döljer kartan helt. "
            "Säkert läge tillämpar samma gränser frivilligt."
        ),
        "minimap.about.port": "Om den här porten",
        "minimap.about.port.body": (
            "En nativ Java-port för Eaglercraft 1.8.8 (TeaVM och LWJGL för dator), inspirerad "
            "av Xaero's Minimap för Minecraft 1.8.8. Inte kopplad till thexaero. Vissa "
            "mod-integrationer (World Map, teleport-plugin, spårade spelare) saknas; "
            "teleportering använder chattkommandon."
        ),
        "minimap.about.footer": "Originalmod av thexaero. Ursprungliga översättningar under CC0 1.0.",
        "minimap.about.openLink": "CurseForge-sida",
        "minimap.about.openLink.tooltip": "Öppna den ursprungliga Xaero's Minimap-sidan på CurseForge",
        "minimap.gui.about": "Om",
        "minimap.gui.settingsTitle": "Inställningar för Xaero's Minimap",
        "minimap.gui.optionsButton": "Minikarta...",
        "minimap.gui.videoSettingsEntry": "Minikarta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Okänd dimension",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "no_NO": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Om Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap av thexaero, portert nativt til Eaglercraft 1.8.8. "
            "Den kjører direkte i klienten uten Forge-mod eller eksterne kartfiler."
        ),
        "minimap.about.features": "Kart og radar",
        "minimap.about.features.body": (
            "Firkantet eller roterende rundt minikart med terrengdybde og skråninger, biomfarger, "
            "automatiske hulekart, chunk-rutenett, slime-chunks, lyslag og innstillbar "
            "enhetsradar. Kartfliser lagres i minnet og eventuelt i nettleserens virtuelle filsystem."
        ),
        "minimap.about.keys": "Standardtaster",
        "minimap.about.keys.body": (
            "Y åpner disse innstillingene. Hold Z for å forstørre kartet. I og O zoomer inn og "
            "ut. B lager et veipunkt, Numpad + med en gang (snik for midlertidig) og U åpner "
            "listen. Alle taster kan endres under Kontroller."
        ),
        "minimap.about.waypoints": "Veipunkter og underverdener",
        "minimap.about.waypoints.body": (
            "Veipunkter vises på kartet og som lysstråler i verden, med automatiske "
            "dødspunkter og 1:8-konvertering mellom Nether og Overworld. Enspiller bruker én "
            "underverden; servere starter i en automatisk som deles ved lange teleporteringer. "
            "Ctrl+klikk på Underverden styrer globale veipunkter."
        ),
        "minimap.about.fairplay": "Fair-play og serverregler",
        "minimap.about.fairplay.body": (
            "Servere kan begrense funksjoner med Xaero fair-play-koder i chatten: fair-play "
            "slår av radar og huler utenfor Nether, og no-minimap skjuler hele kartet. "
            "Sikker modus bruker de samme grensene frivillig."
        ),
        "minimap.about.port": "Om denne porten",
        "minimap.about.port.body": (
            "En nativ Java-port for Eaglercraft 1.8.8 (TeaVM og LWJGL for PC), inspirert av "
            "Xaero's Minimap for Minecraft 1.8.8. Ikke tilknyttet thexaero. Enkelte "
            "mod-integrasjoner (World Map, teleport-tillegg, sporede spillere) mangler; "
            "teleportering bruker chattekommandoer."
        ),
        "minimap.about.footer": "Original mod av thexaero. Originale oversettelser under CC0 1.0.",
        "minimap.about.openLink": "CurseForge-side",
        "minimap.about.openLink.tooltip": "Åpne den originale Xaero's Minimap-siden på CurseForge",
        "minimap.gui.about": "Om",
        "minimap.gui.settingsTitle": "Xaero's Minimap-innstillinger",
        "minimap.gui.optionsButton": "Minikart...",
        "minimap.gui.videoSettingsEntry": "Minikart...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Ukjent dimensjon",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "fi_FI": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Tietoja: Xaero's Minimap",
        "minimap.about.intro": (
            "Thexaeron Xaero's Minimap, siirretty natiivisti Eaglercraft 1.8.8:een. "
            "Se toimii suoraan asiakasohjelmassa ilman Forge-modia tai ulkoisia karttatiedostoja."
        ),
        "minimap.about.features": "Kartta ja tutka",
        "minimap.about.features.body": (
            "Neliömäinen tai pyörivä ympyräminikartta maaston syvyydellä ja rinteillä, "
            "biomien väreillä, automaattisilla luolakartoilla, chunk-ruudukolla, "
            "limachunkeilla, valokerroksella ja muokattavalla oliotutkalla. Karttalaatat "
            "tallennetaan muistiin ja haluttaessa selaimen virtuaaliseen tiedostojärjestelmään."
        ),
        "minimap.about.keys": "Oletusnäppäimet",
        "minimap.about.keys.body": (
            "Y avaa nämä asetukset. Pidä Z pohjassa suurentaaksesi kartan. I ja O zoomaavat. "
            "B luo reittipisteen, Numpad + heti (kyyristelevä väliaikaisen) ja U avaa listan. "
            "Kaikki näppäimet voi vaihtaa Ohjaimet-valikossa."
        ),
        "minimap.about.waypoints": "Reittipisteet ja alimaailmat",
        "minimap.about.waypoints.body": (
            "Pisteet näkyvät kartalla ja valonsäteinä maailmassa, automaattisilla "
            "kuolemapisteillä ja 1:8-muunnoksella Netherin ja Overworldin välillä. "
            "Yksinpeli käyttää yhtä alimaailmaa; palvelimet aloittavat automaattisesta, joka "
            "jakautuu kaukaisen teleporttauksen jälkeen. Ctrl+klikkaus Alimaailmaan hallitsee globaaleja pisteitä."
        ),
        "minimap.about.fairplay": "Reilu peli ja palvelimen säännöt",
        "minimap.about.fairplay.body": (
            "Palvelimet voivat rajoittaa ominaisuuksia Xaeron fair-play-koodeilla chatissa: "
            "fair-play poistaa tutkan ja luolat Netherin ulkopuolella, ja no-minimap piilottaa "
            "kartan kokonaan. Turvallinen tila käyttää samoja rajoja vapaaehtoisesti."
        ),
        "minimap.about.port": "Tietoja tästä portista",
        "minimap.about.port.body": (
            "Natiivi Java-portti Eaglercraft 1.8.8:lle (TeaVM ja työpöydän LWJGL), innoittamana "
            "Minecraft 1.8.8:n Xaero's Minimapista. Ei sidoksissa thexaeroon. Jotkin modin "
            "integraatiot (World Map, teleport-lisäosat, seuratut pelaajat) puuttuvat; "
            "teleporttaus käyttää chat-komentoja."
        ),
        "minimap.about.footer": "Alkuperäinen modi: thexaero. Alkuperäiset käännökset CC0 1.0.",
        "minimap.about.openLink": "CurseForge-sivu",
        "minimap.about.openLink.tooltip": "Avaa alkuperäinen Xaero's Minimap -sivu CurseForgessa",
        "minimap.gui.about": "Tietoja",
        "minimap.gui.settingsTitle": "Xaero's Minimap -asetukset",
        "minimap.gui.optionsButton": "Minikartta...",
        "minimap.gui.videoSettingsEntry": "Minikartta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Tuntematon ulottuvuus",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "et_EE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap teave",
        "minimap.about.intro": (
            "Thexaero Xaero's Minimap, natiivselt porteeritud Eaglercraft 1.8.8-le. "
            "Töötab otse kliendis ilma Forge-moodi või väliste kaardifailideta."
        ),
        "minimap.about.features": "Kaart ja radar",
        "minimap.about.features.body": (
            "Ruudukujuline või pöörlev ümmargune minikaart maastiku sügavuse ja nõlvadega, "
            "bioomide värvidega, automaatsete koobaskaartidega, chunkide võrgustikuga, "
            "limachunkidega, valguskihiga ja häälestatava olemite radariga. Kaardiplaate "
            "hoitakse mälus ja soovi korral brauseri virtuaalses failisüsteemis."
        ),
        "minimap.about.keys": "Vaikeklahvid",
        "minimap.about.keys.body": (
            "Y avab need sätted. Hoia Z all kaardi suurendamiseks. I ja O suumivad. B loob "
            "teepunkti, Numpad + kohe (hiilides ajutise) ja U avab loendi. Kõiki klahve saab "
            "muuta Juhtnuppude all."
        ),
        "minimap.about.waypoints": "Teepunktid ja alammaailmad",
        "minimap.about.waypoints.body": (
            "Teepunktid on näha kaardil ja valguskiirtena maailmas, automaatsete surmapunktide "
            "ja 1:8 teisendusega Netheri ja Overworldi vahel. Üksikmäng kasutab ühte "
            "alammaailma; serverid algavad automaatsega, mis jaguneb kaugele teleportimisel. "
            "Ctrl+klõps Alammaailmal haldab globaalseid teepunkte."
        ),
        "minimap.about.fairplay": "Fair-play ja serveri reeglid",
        "minimap.about.fairplay.body": (
            "Serverid saavad funktsioone piirata Xaero fair-play koodidega vestluses: "
            "fair-play lülitab radarit ja koopaid väljaspool Netherit välja ning no-minimap "
            "peidab kaardi täielikult. Turvarežiim rakendab samu piiranguid vabatahtlikult."
        ),
        "minimap.about.port": "Selle pordi kohta",
        "minimap.about.port.body": (
            "Natiivne Java-port Eaglercraft 1.8.8 jaoks (TeaVM ja LWJGL arvutile), inspireeritud "
            "Minecraft 1.8.8 Xaero's Minimapist. Ei ole seotud thexaeroga. Mõned modi "
            "integreerimised (World Map, teleportimise pluginad, jälgitavad mängijad) puuduvad; "
            "teleportimine kasutab vestluskäske."
        ),
        "minimap.about.footer": "Originaalmod: thexaero. Originaaltõlked litsentsil CC0 1.0.",
        "minimap.about.openLink": "CurseForge'i leht",
        "minimap.about.openLink.tooltip": "Ava Xaero's Minimapi algne leht CurseForge'is",
        "minimap.gui.about": "Teave",
        "minimap.gui.settingsTitle": "Xaero's Minimapi sätted",
        "minimap.gui.optionsButton": "Minikaart...",
        "minimap.gui.videoSettingsEntry": "Minikaart...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Tundmatu dimensioon",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "lv_LV": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Par Xaero's Minimap",
        "minimap.about.intro": (
            "Thexaero Xaero's Minimap, natīvi pārnesta uz Eaglercraft 1.8.8. "
            "Tā darbojas tieši klientā bez Forge moda vai ārējām kartes datnēm."
        ),
        "minimap.about.features": "Karte un radars",
        "minimap.about.features.body": (
            "Kvadrātveida vai rotējoša apaļa minimape ar reljefa dziļumu un nogāzēm, biomu "
            "krāsām, automātiskām alu kartēm, čanku režģi, gļotu čankiem, apgaismojuma slāni "
            "un konfigurējamu entītiju radaru. Kartes fragmenti tiek glabāti kešatmiņā un "
            "pēc izvēles pārlūka virtuālajā datņu sistēmā."
        ),
        "minimap.about.keys": "Noklusējuma taustiņi",
        "minimap.about.keys.body": (
            "Y atver šos iestatījumus. Turiet Z, lai palielinātu karti. I un O tuvina un tālina. "
            "B izveido punktu, Numpad + uzreiz (lūstoties — pagaidu), bet U atver sarakstu. "
            "Visus taustiņus var mainīt Vadībā."
        ),
        "minimap.about.waypoints": "Punkti un apakšpasaules",
        "minimap.about.waypoints.body": (
            "Punkti redzami kartē un kā gaismas stari pasaulē, ar automātiskiem nāves punktiem "
            "un 1:8 pārrēķinu starp Netheru un Overworldu. Vienspēlētāja režīmā ir viena "
            "apakšpasaule; serveri sāk ar automātisko, kas sadalās pēc tālas teleportācijas. "
            "Ctrl+klikšķis uz Apakšpasaules pārvalda globālos punktus."
        ),
        "minimap.about.fairplay": "Godīga spēle un servera noteikumi",
        "minimap.about.fairplay.body": (
            "Serveri var ierobežot funkcijas ar Xaero fair-play kodiem tērzēšanā: fair-play "
            "izslēdz radaru un alas ārpus Nethera, bet no-minimap pilnībā paslēpj karti. "
            "Drošais režīms pats piemēro tādus pašus ierobežojumus."
        ),
        "minimap.about.port": "Par šo portu",
        "minimap.about.port.body": (
            "Natīvs Java ports Eaglercraft 1.8.8 (TeaVM un LWJGL datoram), iedvesmots no "
            "Xaero's Minimap Minecraft 1.8.8. Nav saistīts ar thexaero. Dažas moda integrācijas "
            "(World Map, teleportācijas spraudņi, izsekotie spēlētāji) nav pieejamas; "
            "teleportācija izmanto tērzēšanas komandas."
        ),
        "minimap.about.footer": "Oriģinālais mods: thexaero. Oriģinālie tulkojumi ar CC0 1.0.",
        "minimap.about.openLink": "CurseForge lapa",
        "minimap.about.openLink.tooltip": "Atvērt oriģinālo Xaero's Minimap lapu CurseForge",
        "minimap.gui.about": "Par",
        "minimap.gui.settingsTitle": "Xaero's Minimap iestatījumi",
        "minimap.gui.optionsButton": "Minikarte...",
        "minimap.gui.videoSettingsEntry": "Minikarte...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Nezināma dimensija",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "lt_LT": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Apie Xaero's Minimap",
        "minimap.about.intro": (
            "Thexaero sukurta Xaero's Minimap, natyviai perkelta į Eaglercraft 1.8.8. "
            "Veikia tiesiogiai kliente be Forge modifikacijos ar išorinių žemėlapio failų."
        ),
        "minimap.about.features": "Žemėlapis ir radaras",
        "minimap.about.features.body": (
            "Kvadratinis ar besisukantis apvalus mini žemėlapis su reljefo gyliu ir šlaitais, "
            "biomų spalvomis, automatiniais urvų žemėlapiais, chunkų tinkleliu, gleivių "
            "chunkais, apšvietimo sluoksniu ir konfigūruojamu esybių radaru. Plytelės "
            "saugomos atmintyje ir pasirinktinai naršyklės virtualioje failų sistemoje."
        ),
        "minimap.about.keys": "Numatytieji klavišai",
        "minimap.about.keys.body": (
            "Y atidaro šiuos nustatymus. Laikykite Z, kad padidintumėte žemėlapį. I ir O "
            "keičia mastelį. B sukuria tašką, Numpad + iš karto (slinkstant – laikiną), "
            "o U atidaro sąrašą. Visus klavišus galima pakeisti Valdyme."
        ),
        "minimap.about.waypoints": "Taškai ir popasauliai",
        "minimap.about.waypoints.body": (
            "Taškai matomi žemėlapyje ir kaip šviesos spinduliai pasaulyje, su automatiniais "
            "mirties taškais ir 1:8 perskaičiavimu tarp Nether ir Overworld. Vieno žaidėjo "
            "režimas turi vieną popasaulį; serveriai prasideda automatinėje, kuri suskyla po "
            "tolimo teleportavimosi. Ctrl+spustelėjimas ant Popasaulio valdo globalius taškus."
        ),
        "minimap.about.fairplay": "Sąžiningas žaidimas ir serverio taisyklės",
        "minimap.about.fairplay.body": (
            "Serveriai gali apriboti funkcijas Xaero fair-play kodais pokalbyje: fair-play "
            "išjungia radarą ir urvus už Nether ribų, o no-minimap visiškai paslepia žemėlapį. "
            "Saugus režimas savanoriškai taiko tuos pačius apribojimus."
        ),
        "minimap.about.port": "Apie šį portą",
        "minimap.about.port.body": (
            "Natyvus Java portas Eaglercraft 1.8.8 (TeaVM ir LWJGL kompiuteriui), įkvėptas "
            "Xaero's Minimap Minecraft 1.8.8. Nesusijęs su thexaero. Kai kurių modifikacijos "
            "integracijų (World Map, teleportavimo priedų, sekamų žaidėjų) nėra; "
            "teleportavimasis naudoja pokalbio komandas."
        ),
        "minimap.about.footer": "Originali modifikacija: thexaero. Originalūs vertimai pagal CC0 1.0.",
        "minimap.about.openLink": "CurseForge puslapis",
        "minimap.about.openLink.tooltip": "Atidaryti originalų Xaero's Minimap puslapį CurseForge",
        "minimap.gui.about": "Apie",
        "minimap.gui.settingsTitle": "Xaero's Minimap nustatymai",
        "minimap.gui.optionsButton": "Mini žemėlapis...",
        "minimap.gui.videoSettingsEntry": "Mini žemėlapis...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Nežinoma dimensija",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "is_IS": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Um Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap eftir thexaero, flutt innlegt yfir á Eaglercraft 1.8.8. "
            "Það keyrir beint í biðlaranum án Forge-mods eða utanaðkomandi kortaskráa."
        ),
        "minimap.about.features": "Kort og ratsjá",
        "minimap.about.features.body": (
            "Ferningslaga eða snúningslaga kringlótt smákort með landslagsdýpt og halla, "
            "lífríkislitum, sjálfvirkum hellakortum, chunk-rist, drulluchunks, ljósalagi og "
            "stillingarhægri veruratsjá. Kortaflísar eru geymdar í skyndiminni og valfrjálst í "
            "sýndarskráarkerfi vafrans."
        ),
        "minimap.about.keys": "Sjálfgefnir lyklar",
        "minimap.about.keys.body": (
            "Y opnar þessar stillingar. Haltu Z inni til að stækka kortið. I og O þysja. "
            "B býr til leiðarpunkt, Numpad + strax (krjúpandi tímabundinn) og U opnar listann. "
            "Hægt er að breyta öllum lyklum undir Stjórntæki."
        ),
        "minimap.about.waypoints": "Leiðarpunktar og undirheimar",
        "minimap.about.waypoints.body": (
            "Punktar sjást á kortinu og sem ljósageislar í heiminum, með sjálfvirkum "
            "dauðapunktum og 1:8 umreikningi milli Nether og Overworld. Einstaklingsleikur "
            "notar einn undirheim; netþjónar byrja í sjálfvirkum sem skiptist við fjarlæga "
            "færslu. Ctrl+smellur á Undirheim stjórnar alþjóðlegum punktum."
        ),
        "minimap.about.fairplay": "Sanngjörn leikur og reglur netþjóns",
        "minimap.about.fairplay.body": (
            "Netþjónar geta takmarkað eiginleika með Xaero fair-play kóðum í spjallinu: "
            "fair-play slökkvar á ratsjá og hellum utan Nether, og no-minimap felur kortið "
            "algjörlega. Öruggur hamur beitir sömu takmörkunum sjálfviljugt."
        ),
        "minimap.about.port": "Um þessa útgáfu",
        "minimap.about.port.body": (
            "Innleg Java-útgáfa fyrir Eaglercraft 1.8.8 (TeaVM og LWJGL fyrir tölvur), "
            "hlaðin innblæstri frá Xaero's Minimap fyrir Minecraft 1.8.8. Ekki tengd thexaero. "
            "Sumar samþættingar (World Map, færsluviðbætur, rakðir leikmenn) vantar; "
            "færsla notar spjallskipanir."
        ),
        "minimap.about.footer": "Upprunalegt mod: thexaero. Upprunalegar þýðingar undir CC0 1.0.",
        "minimap.about.openLink": "CurseForge síða",
        "minimap.about.openLink.tooltip": "Opna upprunalegu Xaero's Minimap síðuna á CurseForge",
        "minimap.gui.about": "Um",
        "minimap.gui.settingsTitle": "Stillingar Xaero's Minimap",
        "minimap.gui.optionsButton": "Smákort...",
        "minimap.gui.videoSettingsEntry": "Smákort...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Óþekkt vídd",
        "minimap.gui.subworld.auto": "Sjálfvirkt",
        "minimap.gui.subworld.spawn": "Spawn",
    },
})

ABOUT_I18N["nn_NO"] = _variant(
    "no_NO",
    minimap__about__intro=(
        "Xaero's Minimap av thexaero, portert nativt til Eaglercraft 1.8.8. "
        "Ho køyrer direkte i klienten utan Forge-mod eller eksterne kartfiler."
    ),
    minimap__about__features__body=(
        "Firkanta eller roterande rundt minikart med terrengdjupn og skråningar, biomfargar, "
        "automatiske holekart, chunk-rutenett, slim-chunks, lyslag og innstillbar "
        "einingradar. Kartfliser blir lagra i minnet og eventuelt i det virtuelle filsystemet i nettlesaren."
    ),
    minimap__about__keys__body=(
        "Y opnar desse innstillingane. Hald Z for å forstørre kartet. I og O zoomar inn og "
        "ut. B lagar eit vegpunkt, Numpad + med ein gong (smyg for mellombels) og U opnar "
        "lista. Alle tastar kan endrast under Kontrollar."
    ),
    minimap__about__waypoints="Vegpunkt og underverder",
    minimap__about__fairplay__body=(
        "Tenarar kan avgrense funksjonar med Xaero fair-play-kodar i praten: fair-play "
        "slår av radar og holer utanfor Nether, og no-minimap skjuler heile kartet. "
        "Trygg modus bruker dei same grensene frivillig."
    ),
    minimap__gui__settingsTitle="Xaero's Minimap-innstillingar",
    minimap__gui__dimension__unknown="Ukjend dimensjon",
)

ABOUT_I18N.update({
    "zh_CN": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "关于 Xaero's Minimap",
        "minimap.about.intro": (
            "由 thexaero 制作的 Xaero's Minimap，已原生移植到 Eaglercraft 1.8.8。"
            "直接在客户端内运行，无需 Forge 模组或外部地图文件。"
        ),
        "minimap.about.features": "地图与雷达",
        "minimap.about.features.body": (
            "方形或旋转圆形小地图，支持地形深度与坡度、生物群系颜色、自动洞穴地图、"
            "区块网格、史莱姆区块、光照覆盖层以及可配置的实体雷达。地图区块缓存在内存中，"
            "并可选择保存到浏览器的虚拟文件系统。"
        ),
        "minimap.about.keys": "默认按键",
        "minimap.about.keys.body": (
            "Y 打开设置。按住 Z 放大小地图。I 和 O 缩放。B 新建路径点，小键盘 + 立即创建"
            "（潜行时为临时路径点），U 打开路径点列表。所有按键均可在“控制 → Xaero's Minimap”中修改。"
        ),
        "minimap.about.waypoints": "路径点与子世界",
        "minimap.about.waypoints.body": (
            "路径点显示在地图上，并在世界中呈现为信标光柱，支持自动死亡点及下界/主世界 1:8 "
            "坐标换算。单人游戏使用单个子世界；服务器从自动子世界开始，远距离传送后会自动分离。"
            "在路径点界面 Ctrl+点击子世界可管理全局路径点。"
        ),
        "minimap.about.fairplay": "公平竞技与服务器规则",
        "minimap.about.fairplay.body": (
            "服务器可通过聊天中的标准 Xaero fair-play 代码限制功能：fair-play 在下界以外"
            "禁用实体雷达和洞穴地图，no-minimap 则完全隐藏小地图。安全模式会主动为你应用相同限制。"
        ),
        "minimap.about.port": "关于本移植版",
        "minimap.about.port.body": (
            "这是面向 Eaglercraft 1.8.8（TeaVM 与桌面 LWJGL）的原生 Java 移植，灵感来自 "
            "Minecraft 1.8.8 的 Xaero's Minimap，与 thexaero 无隶属关系。部分模组专属集成"
            "（World Map 同步、服务器传送插件、玩家追踪）不可用；传送使用聊天命令。"
        ),
        "minimap.about.footer": "原版模组作者：thexaero。上游翻译采用 CC0 1.0（公有领域）。",
        "minimap.about.openLink": "CurseForge 页面",
        "minimap.about.openLink.tooltip": "打开 Xaero's Minimap 的 CurseForge 原始页面",
        "minimap.gui.about": "关于",
        "minimap.gui.settingsTitle": "Xaero's Minimap 设置",
        "minimap.gui.optionsButton": "小地图...",
        "minimap.gui.videoSettingsEntry": "小地图...",
        "minimap.gui.dimension.overworld": "主世界",
        "minimap.gui.dimension.nether": "下界",
        "minimap.gui.dimension.end": "末地",
        "minimap.gui.dimension.unknown": "未知维度",
        "minimap.gui.subworld.auto": "自动",
        "minimap.gui.subworld.spawn": "出生点",
    },
    "zh_TW": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "關於 Xaero's Minimap",
        "minimap.about.intro": (
            "由 thexaero 製作的 Xaero's Minimap，已原生移植至 Eaglercraft 1.8.8。"
            "直接在用戶端內執行，無需 Forge 模組或外部地圖檔案。"
        ),
        "minimap.about.features": "地圖與雷達",
        "minimap.about.features.body": (
            "方形或旋轉圓形小地圖，支援地形深度與坡度、生態域顏色、自動洞穴地圖、"
            "區塊網格、史萊姆區塊、光照覆蓋層以及可設定的實體雷達。地圖圖塊會快取於記憶體中，"
            "並可選擇儲存至瀏覽器的虛擬檔案系統。"
        ),
        "minimap.about.keys": "預設按鍵",
        "minimap.about.keys.body": (
            "Y 開啟設定。按住 Z 放大小地圖。I 和 O 縮放。B 新增路徑點，數字鍵盤 + 立即建立"
            "（潛行時為暫時路徑點），U 開啟路徑點清單。所有按鍵皆可在「控制」中重新綁定。"
        ),
        "minimap.about.waypoints": "路徑點與子世界",
        "minimap.about.waypoints.body": (
            "路徑點顯示於地圖上，並在世界中呈現為信標光束，支援自動死亡點及地獄/主世界 1:8 "
            "座標換算。單人遊戲使用單一子世界；伺服器從自動子世界開始，遠距離傳送後會自動分離。"
            "在路徑點畫面 Ctrl+點擊子世界可管理全域路徑點。"
        ),
        "minimap.about.fairplay": "公平競技與伺服器規則",
        "minimap.about.fairplay.body": (
            "伺服器可透過聊天中的標準 Xaero fair-play 代碼限制功能：fair-play 在地獄以外"
            "停用實體雷達與洞穴地圖，no-minimap 則完全隱藏小地圖。安全模式會主動套用相同限制。"
        ),
        "minimap.about.port": "關於此移植版",
        "minimap.about.port.body": (
            "這是針對 Eaglercraft 1.8.8（TeaVM 與桌面 LWJGL）的原生 Java 移植，靈感來自 "
            "Minecraft 1.8.8 的 Xaero's Minimap，與 thexaero 無隸屬關係。部分模組專屬整合"
            "（World Map 同步、伺服器傳送外掛、玩家追蹤）無法使用；傳送透過聊天指令進行。"
        ),
        "minimap.about.footer": "原版模組作者：thexaero。上游翻譯採用 CC0 1.0（公有領域）。",
        "minimap.about.openLink": "CurseForge 頁面",
        "minimap.about.openLink.tooltip": "開啟 Xaero's Minimap 的 CurseForge 原始頁面",
        "minimap.gui.about": "關於",
        "minimap.gui.settingsTitle": "Xaero's Minimap 設定",
        "minimap.gui.optionsButton": "小地圖...",
        "minimap.gui.videoSettingsEntry": "小地圖...",
        "minimap.gui.dimension.overworld": "主世界",
        "minimap.gui.dimension.nether": "地獄",
        "minimap.gui.dimension.end": "終界",
        "minimap.gui.dimension.unknown": "未知維度",
        "minimap.gui.subworld.auto": "自動",
        "minimap.gui.subworld.spawn": "重生點",
    },
    "ja_JP": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap について",
        "minimap.about.intro": (
            "thexaero による Xaero's Minimap を Eaglercraft 1.8.8 にネイティブ移植しました。"
            "Forge MOD や外部マップファイルなしでクライアント内で動作します。"
        ),
        "minimap.about.features": "マップとレーダー",
        "minimap.about.features.body": (
            "四角形または回転する円形のミニマップ。地形の高低差、バイオームの色、自動洞窟"
            "マップ、チャンクグリッド、スライムチャンク、明るさオーバーレイ、設定可能な"
            "エンティティレーダーを備えます。タイルはメモリと任意でブラウザの仮想ファイルシステムに保存されます。"
        ),
        "minimap.about.keys": "初期キー設定",
        "minimap.about.keys.body": (
            "Y で設定を開きます。Z 長押しで拡大、I と O でズームします。B でウェイポイント"
            "作成、テンキー + で即座に作成（スニークで一時的）、U で一覧を開きます。"
            "すべて「操作設定 → Xaero's Minimap」で変更できます。"
        ),
        "minimap.about.waypoints": "ウェイポイントとサブワールド",
        "minimap.about.waypoints.body": (
            "ウェイポイントはマップ上とワールド内のビーコン光柱に表示され、自動デスポイントや"
            "ネザー/オーバーワールドの 1:8 座標変換に対応します。シングルプレイは1つの"
            "サブワールドを使い、サーバーでは遠距離テレポート時に自動サブワールドが分割されます。"
            "サブワールドを Ctrl+クリックでグローバルウェイポイントを管理します。"
        ),
        "minimap.about.fairplay": "フェアプレイとサーバールール",
        "minimap.about.fairplay.body": (
            "サーバーはチャットの標準 Xaero フェアプレイコードで機能を制限できます。"
            "fair-play はネザー以外のレーダーと洞窟マップを無効化し、no-minimap はミニマップを"
            "完全に隠します。セーフモードを使えば同じ制限を自分で適用できます。"
        ),
        "minimap.about.port": "この移植版について",
        "minimap.about.port.body": (
            "Minecraft 1.8.8 用 Xaero's Minimap に着想を得た Eaglercraft 1.8.8（TeaVM および"
            "デスクトップ LWJGL）向けネイティブ Java 移植です。thexaero とは無関係です。"
            "World Map 連携やサーバー側テレポートプラグインなどの MOD 専用機能はなく、"
            "テレポートにはチャットコマンドを使用します。"
        ),
        "minimap.about.footer": "原作 MOD: thexaero。上流の翻訳は CC0 1.0（パブリックドメイン）です。",
        "minimap.about.openLink": "CurseForge ページ",
        "minimap.about.openLink.tooltip": "CurseForge の公式 Xaero's Minimap ページを開く",
        "minimap.gui.about": "情報",
        "minimap.gui.settingsTitle": "Xaero's Minimap 設定",
        "minimap.gui.optionsButton": "ミニマップ...",
        "minimap.gui.videoSettingsEntry": "ミニマップ...",
        "minimap.gui.dimension.overworld": "オーバーワールド",
        "minimap.gui.dimension.nether": "ネザー",
        "minimap.gui.dimension.end": "ジ・エンド",
        "minimap.gui.dimension.unknown": "不明なディメンション",
        "minimap.gui.subworld.auto": "自動",
        "minimap.gui.subworld.spawn": "スポーン",
    },
    "ko_KR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap 정보",
        "minimap.about.intro": (
            "thexaero의 Xaero's Minimap을 Eaglercraft 1.8.8용으로 네이티브 이식했습니다. "
            "Forge 모드나 외부 지도 파일 없이 클라이언트 안에서 바로 작동합니다."
        ),
        "minimap.about.features": "지도 및 레이더",
        "minimap.about.features.body": (
            "지형 깊이와 경사, 생물 군계 색상, 자동 동굴 지도, 청크 격자, 슬라임 청크, "
            "밝기 오버레이와 사용자 지정 엔티티 레이더를 제공하는 사각형 또는 회전 원형 미니맵입니다. "
            "지도 타일은 메모리에 캐시되며 선택 시 브라우저 가상 파일 시스템에 저장됩니다."
        ),
        "minimap.about.keys": "기본 단축키",
        "minimap.about.keys.body": (
            "Y로 설정을 엽니다. Z를 누르고 있으면 미니맵이 커집니다. I와 O로 확대/축소합니다. "
            "B는 새 경유지를 만들고, 숫자패드 +는 즉시 생성(웅크리기 시 임시 경유지)하며, "
            "U는 목록을 엽니다. 모든 키는 조작 설정 → Xaero's Minimap에서 변경할 수 있습니다."
        ),
        "minimap.about.waypoints": "경유지와 하위 세계",
        "minimap.about.waypoints.body": (
            "경유지는 지도와 월드의 빛기둥으로 표시되며, 자동 사망 지점과 네더/오버월드 1:8 "
            "좌표 변환을 지원합니다. 싱글플레이는 하나의 하위 세계를 쓰고, 서버는 멀리 순간이동하면 "
            "분리되는 자동 하위 세계로 시작합니다. 하위 세계를 Ctrl+클릭하면 전역 경유지를 관리합니다."
        ),
        "minimap.about.fairplay": "페어플레이 및 서버 규칙",
        "minimap.about.fairplay.body": (
            "서버는 채팅의 표준 Xaero 페어플레이 코드로 기능을 제한할 수 있습니다. "
            "fair-play는 네더 밖에서 레이더와 동굴 지도를 끄고, no-minimap은 미니맵을 완전히 숨깁니다. "
            "안전 모드를 켜면 같은 제한을 스스로 적용할 수 있습니다."
        ),
        "minimap.about.port": "이 이식 버전 정보",
        "minimap.about.port.body": (
            "Minecraft 1.8.8용 Xaero's Minimap에서 영감을 받은 Eaglercraft 1.8.8(TeaVM 및 "
            "데스크톱 LWJGL)용 네이티브 Java 포트입니다. thexaero와 무관합니다. World Map 연동, "
            "서버 순간이동 플러그인, 플레이어 추적 등 모드 전용 연동은 없으며 순간이동은 채팅 명령어를 사용합니다."
        ),
        "minimap.about.footer": "원본 모드 제작: thexaero. 원본 번역은 CC0 1.0(퍼블릭 도메인)입니다.",
        "minimap.about.openLink": "CurseForge 페이지",
        "minimap.about.openLink.tooltip": "CurseForge의 원본 Xaero's Minimap 페이지 열기",
        "minimap.gui.about": "정보",
        "minimap.gui.settingsTitle": "Xaero's Minimap 설정",
        "minimap.gui.optionsButton": "미니맵...",
        "minimap.gui.videoSettingsEntry": "미니맵...",
        "minimap.gui.dimension.overworld": "오버월드",
        "minimap.gui.dimension.nether": "네더",
        "minimap.gui.dimension.end": "엔드",
        "minimap.gui.dimension.unknown": "알 수 없는 차원",
        "minimap.gui.subworld.auto": "자동",
        "minimap.gui.subworld.spawn": "스폰",
    },
    "vi_VN": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Giới thiệu Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap của thexaero, được chuyển thể gốc sang Eaglercraft 1.8.8. "
            "Chạy ngay trong client mà không cần mod Forge hay tệp bản đồ bên ngoài."
        ),
        "minimap.about.features": "Bản đồ & Radar",
        "minimap.about.features.body": (
            "Minimap hình vuông hoặc tròn xoay với độ sâu địa hình và sườn dốc, màu quần xã, "
            "bản đồ hang động tự động, lưới chunk, chunk slime, lớp phủ ánh sáng và radar thực "
            "thể tùy chỉnh. Ô bản đồ được lưu trong bộ nhớ đệm và tùy chọn ghi vào hệ thống "
            "tệp ảo của trình duyệt."
        ),
        "minimap.about.keys": "Phím mặc định",
        "minimap.about.keys.body": (
            "Y mở cài đặt này. Giữ Z để phóng lớn minimap. I và O để thu phóng. B tạo điểm "
            "đánh dấu, Numpad + tạo ngay lập tức (giữ lén lút cho điểm tạm thời) và U mở "
            "danh sách. Mọi phím đều đổi được trong Điều khiển → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Điểm đánh dấu & Thế giới phụ",
        "minimap.about.waypoints.body": (
            "Điểm đánh dấu hiện trên bản đồ và dưới dạng cột sáng trong thế giới, có điểm tử "
            "vong tự động và quy đổi 1:8 giữa Nether/Overworld. Chơi đơn dùng một thế giới phụ; "
            "máy chủ bắt đầu ở chế độ tự động và tách ra khi dịch chuyển xa. Ctrl+nhấp vào "
            "Thế giới phụ để quản lý điểm toàn cục."
        ),
        "minimap.about.fairplay": "Fair-play & Luật máy chủ",
        "minimap.about.fairplay.body": (
            "Máy chủ có thể giới hạn tính năng bằng mã fair-play Xaero trong chat: fair-play "
            "tắt radar và hang động ngoài Nether, còn no-minimap ẩn hoàn toàn minimap. "
            "Chế độ An toàn tự áp dụng các giới hạn tương tự cho bạn."
        ),
        "minimap.about.port": "Về bản chuyển thể này",
        "minimap.about.port.body": (
            "Bản chuyển thể Java gốc cho Eaglercraft 1.8.8 (TeaVM và LWJGL máy tính), lấy cảm "
            "hứng từ Xaero's Minimap cho Minecraft 1.8.8. Không liên kết với thexaero. Một số "
            "tích hợp riêng của mod (World Map, plugin dịch chuyển, người chơi theo dõi) không "
            "có sẵn; dịch chuyển dùng lệnh chat."
        ),
        "minimap.about.footer": "Mod gốc bởi thexaero. Bản dịch gốc theo giấy phép CC0 1.0.",
        "minimap.about.openLink": "Trang CurseForge",
        "minimap.about.openLink.tooltip": "Mở trang Xaero's Minimap gốc trên CurseForge",
        "minimap.gui.about": "Giới thiệu",
        "minimap.gui.settingsTitle": "Cài đặt Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Chiều không gian lạ",
        "minimap.gui.subworld.auto": "Tự động",
        "minimap.gui.subworld.spawn": "Điểm hồi sinh",
    },
    "th_TH": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "เกี่ยวกับ Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap โดย thexaero พอร์ตแบบเนทีฟสำหรับ Eaglercraft 1.8.8 "
            "ทำงานในไคลเอนต์โดยตรง ไม่ต้องใช้ม็อด Forge หรือไฟล์แผนที่ภายนอก"
        ),
        "minimap.about.features": "แผนที่และเรดาร์",
        "minimap.about.features.body": (
            "มินิแมพทรงสี่เหลี่ยมหรือวงกลมหมุนได้ แสดงความลึกและความลาดชันของภูมิประเทศ สีไบโอม "
            "แผนที่ถ้ำอัตโนมัติ เส้นตารางชังก์ ชังก์สไลม์ การซ้อนทับแสง และเรดาร์เอนทิตีที่ปรับแต่งได้ "
            "แคชชิ้นส่วนแผนที่ไว้ในหน่วยความจำ และเลือกบันทึกลงระบบไฟล์เสมือนของเบราว์เซอร์ได้"
        ),
        "minimap.about.keys": "ปุ่มควบคุมเริ่มต้น",
        "minimap.about.keys.body": (
            "Y เปิดการตั้งค่านี้ กด Z ค้างเพื่อขยายมินิแมพ I และ O ซูมเข้าออก B สร้างเวย์พอยต์ "
            "Numpad + สร้างทันที (ย่อตัวเพื่อสร้างแบบชั่วคราว) และ U เปิดรายการ "
            "เปลี่ยนปุ่มทั้งหมดได้ในการควบคุม → Xaero's Minimap"
        ),
        "minimap.about.waypoints": "เวย์พอยต์และโลกย่อย",
        "minimap.about.waypoints.body": (
            "เวย์พอยต์แสดงบนแผนที่และเป็นลำแสงในโลก พร้อมจุดตายอัตโนมัติและการแปลงพิกัด 1:8 "
            "ระหว่างเนเธอร์กับโอเวอร์เวิลด์ โหมดเล่นคนเดียวใช้โลกย่อยเดียว ส่วนเซิร์ฟเวอร์เริ่มด้วย"
            "โลกย่อยอัตโนมัติที่แยกออกเมื่อวาร์ปไกล กด Ctrl+คลิกที่โลกย่อยเพื่อจัดการเวย์พอยต์ส่วนกลาง"
        ),
        "minimap.about.fairplay": "Fair-Play และกฎเซิร์ฟเวอร์",
        "minimap.about.fairplay.body": (
            "เซิร์ฟเวอร์สามารถจำกัดฟีเจอร์ด้วยรหัส fair-play มาตรฐานของ Xaero ในแชท: "
            "fair-play ปิดเรดาร์และแผนที่ถ้ำนอกเนเธอร์ ส่วน no-minimap ซ่อนมินิแมพทั้งหมด "
            "โหมดปลอดภัยจะบังคับใช้ข้อจำกัดเดียวกันนี้กับตัวคุณเอง"
        ),
        "minimap.about.port": "เกี่ยวกับพอร์ตนี้",
        "minimap.about.port.body": (
            "พอร์ต Java เนทีฟสำหรับ Eaglercraft 1.8.8 (TeaVM และ LWJGL เดสก์ท็อป) ได้แรงบันดาลใจจาก "
            "Xaero's Minimap สำหรับ Minecraft 1.8.8 ไม่เกี่ยวข้องกับ thexaero การเชื่อมต่อเฉพาะม็อดบางอย่าง "
            "(เช่น World Map ปลั๊กอินวาร์ปฝั่งเซิร์ฟเวอร์ ผู้เล่นที่ติดตาม) ไม่มีให้ใช้ การวาร์ปใช้คำสั่งแชท"
        ),
        "minimap.about.footer": "ม็อดต้นฉบับโดย thexaero คำแปลต้นทางใช้สัญญาอนุญาต CC0 1.0 (สาธารณสมบัติ)",
        "minimap.about.openLink": "หน้า CurseForge",
        "minimap.about.openLink.tooltip": "เปิดหน้า Xaero's Minimap ต้นฉบับบน CurseForge",
        "minimap.gui.about": "เกี่ยวกับ",
        "minimap.gui.settingsTitle": "ตั้งค่า Xaero's Minimap",
        "minimap.gui.optionsButton": "มินิแมพ...",
        "minimap.gui.videoSettingsEntry": "มินิแมพ...",
        "minimap.gui.dimension.overworld": "โอเวอร์เวิลด์",
        "minimap.gui.dimension.nether": "เนเธอร์",
        "minimap.gui.dimension.end": "ดิเอนด์",
        "minimap.gui.dimension.unknown": "มิติที่ไม่รู้จัก",
        "minimap.gui.subworld.auto": "อัตโนมัติ",
        "minimap.gui.subworld.spawn": "จุดเกิด",
    },
    "id_ID": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Tentang Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap oleh thexaero, di-porting secara native ke Eaglercraft 1.8.8. "
            "Berjalan langsung di dalam klien tanpa mod Forge atau berkas peta eksternal."
        ),
        "minimap.about.features": "Peta & Radar",
        "minimap.about.features.body": (
            "Minimap persegi atau lingkaran berputar dengan kedalaman medan dan lereng, warna "
            "bioma, peta gua otomatis, kisi chunk, chunk slime, lapisan cahaya, dan radar "
            "entitas yang dapat diatur. Ubin peta disimpan di memori dan opsional di sistem "
            "berkas virtual peramban."
        ),
        "minimap.about.keys": "Tombol Bawaan",
        "minimap.about.keys.body": (
            "Y membuka pengaturan ini. Tahan Z untuk memperbesar minimap. I dan O untuk zoom. "
            "B membuat waypoint baru, Numpad + membuatnya seketika (menyelinap untuk sementara) "
            "dan U membuka daftar. Semua tombol dapat diubah di Kontrol → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Waypoint & Sub-Dunia",
        "minimap.about.waypoints.body": (
            "Waypoint tampil di peta dan sebagai sinar suar di dunia, dengan titik kematian "
            "otomatis dan konversi 1:8 Nether/Overworld. Pemain tunggal memakai satu sub-dunia; "
            "server mulai di sub-dunia otomatis yang terbagi setelah teleportasi jauh. "
            "Ctrl+klik Sub-Dunia mengelola waypoint global."
        ),
        "minimap.about.fairplay": "Fair-Play & Aturan Server",
        "minimap.about.fairplay.body": (
            "Server dapat membatasi fitur dengan kode fair-play Xaero di chat: fair-play "
            "mematikan radar dan gua di luar Nether, sedangkan no-minimap menyembunyikan "
            "minimap sepenuhnya. Mode Aman menerapkan batas yang sama secara mandiri."
        ),
        "minimap.about.port": "Tentang Port Ini",
        "minimap.about.port.body": (
            "Port Java native untuk Eaglercraft 1.8.8 (TeaVM dan LWJGL desktop), terinspirasi "
            "dari Xaero's Minimap untuk Minecraft 1.8.8. Tidak berafiliasi dengan thexaero. "
            "Beberapa integrasi khusus mod (World Map, plugin teleport server, pemain terlacak) "
            "tidak tersedia; teleportasi memakai perintah chat."
        ),
        "minimap.about.footer": "Mod asli oleh thexaero. Terjemahan asli berlisensi CC0 1.0.",
        "minimap.about.openLink": "Halaman CurseForge",
        "minimap.about.openLink.tooltip": "Buka halaman asli Xaero's Minimap di CurseForge",
        "minimap.gui.about": "Tentang",
        "minimap.gui.settingsTitle": "Pengaturan Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Dimensi Tak Dikenal",
        "minimap.gui.subworld.auto": "Otomatis",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "ms_MY": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Perihal Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap oleh thexaero, dipindahkan secara natif ke Eaglercraft 1.8.8. "
            "Berjalan terus dalam klien tanpa mod Forge atau fail peta luaran."
        ),
        "minimap.about.features": "Peta & Radar",
        "minimap.about.features.body": (
            "Minipeta segi empat atau bulat berputar dengan kedalaman rupa bumi dan cerun, "
            "warna bioma, peta gua automatik, grid chunk, chunk slime, tindihan cahaya dan "
            "radar entiti boleh laras. Jubin peta disimpan dalam ingatan dan secara pilihan "
            "dalam sistem fail maya pelayar."
        ),
        "minimap.about.keys": "Kekunci Lalai",
        "minimap.about.keys.body": (
            "Y membuka tetapan ini. Tahan Z untuk membesarkan minipeta. I dan O mengezum. "
            "B mencipta titik tuju, Numpad + serta-merta (menyelinap untuk sementara) dan U "
            "membuka senarai. Semua kekunci boleh diubah dalam Kawalan → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Titik Tuju & Subdunia",
        "minimap.about.waypoints.body": (
            "Titik tuju kelihatan pada peta dan sebagai alur cahaya dalam dunia, dengan titik "
            "kematian automatik dan penukaran 1:8 Nether/Overworld. Pemain tunggal menggunakan "
            "satu subdunia; pelayan bermula dalam subdunia automatik yang berpecah selepas "
            "teleportasi jauh. Ctrl+klik Subdunia mengurus titik tuju global."
        ),
        "minimap.about.fairplay": "Fair-Play & Peraturan Pelayan",
        "minimap.about.fairplay.body": (
            "Pelayan boleh mengehadkan ciri dengan kod fair-play Xaero dalam sembang: fair-play "
            "mematikan radar dan gua di luar Nether, manakala no-minimap menyembunyikan "
            "minipeta sepenuhnya. Mod Selamat mengenakan had yang sama pada diri anda."
        ),
        "minimap.about.port": "Perihal Port Ini",
        "minimap.about.port.body": (
            "Port Java natif untuk Eaglercraft 1.8.8 (TeaVM dan LWJGL desktop), diilhamkan "
            "oleh Xaero's Minimap untuk Minecraft 1.8.8. Tidak bergabung dengan thexaero. "
            "Sesetengah integrasi khusus mod (World Map, pemalam teleport pelayan, pemain "
            "diikuti) tiada; teleportasi menggunakan arahan sembang."
        ),
        "minimap.about.footer": "Mod asal oleh thexaero. Terjemahan asal di bawah CC0 1.0.",
        "minimap.about.openLink": "Halaman CurseForge",
        "minimap.about.openLink.tooltip": "Buka halaman asal Xaero's Minimap di CurseForge",
        "minimap.gui.about": "Perihal",
        "minimap.gui.settingsTitle": "Tetapan Xaero's Minimap",
        "minimap.gui.optionsButton": "Minipeta...",
        "minimap.gui.videoSettingsEntry": "Minipeta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Dimensi Tidak Diketahui",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "fil_PH": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Tungkol sa Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap ni thexaero, native na i-port sa Eaglercraft 1.8.8. "
            "Tumatakbo nang direkta sa client nang walang Forge mod o panlabas na map file."
        ),
        "minimap.about.features": "Mapa at Radar",
        "minimap.about.features.body": (
            "Parisukat o umiikot na bilog na minimap na may lalim ng lupa at dalisdis, kulay "
            "ng biome, awtomatikong mapa ng kuweba, chunk grid, slime chunks, light overlay "
            "at naaayos na entity radar. Naka-cache ang mga tile sa memorya at opsyonal na "
            "nase-save sa virtual file system ng browser."
        ),
        "minimap.about.keys": "Mga Default na Key",
        "minimap.about.keys.body": (
            "Y para buksan ang mga setting na ito. Hawakan ang Z para palakihin ang minimap. "
            "I at O para mag-zoom. B para gumawa ng waypoint, Numpad + agad-agad (nakayuko para "
            "pansamantala) at U para buksan ang listahan. Mababago lahat sa Controls."
        ),
        "minimap.about.waypoints": "Mga Waypoint at Sub-World",
        "minimap.about.waypoints.body": (
            "Lumalabas ang mga waypoint sa mapa at bilang sinag ng liwanag sa mundo, may "
            "awtomatikong deathpoint at 1:8 conversion sa pagitan ng Nether at Overworld. "
            "Isang sub-world sa singleplayer; awtomatiko sa server na naghihiwalay pagkatapos "
            "ng malayong teleport. Ctrl+click sa Sub-World para sa global waypoints."
        ),
        "minimap.about.fairplay": "Fair-Play at Mga Tuntunin ng Server",
        "minimap.about.fairplay.body": (
            "Maaaring maglimita ang mga server gamit ang Xaero fair-play codes sa chat: "
            "dinidisable ng fair-play ang radar at kuweba sa labas ng Nether, at itinatago "
            "ng no-minimap ang buong minimap. Kusa ring naglalagay ng parehong limit ang Safe Mode."
        ),
        "minimap.about.port": "Tungkol sa Port na Ito",
        "minimap.about.port.body": (
            "Native na Java port para sa Eaglercraft 1.8.8 (TeaVM at desktop LWJGL), hango sa "
            "Xaero's Minimap para sa Minecraft 1.8.8. Hindi kaanib ni thexaero. Walang ilang "
            "mod-only integration (World Map sync, server teleport plugin, tracked players); "
            "gumagamit ng chat command ang teleport."
        ),
        "minimap.about.footer": "Orihinal na mod ni thexaero. Mga orihinal na salin sa ilalim ng CC0 1.0.",
        "minimap.about.openLink": "Pahina sa CurseForge",
        "minimap.about.openLink.tooltip": "Buksan ang orihinal na pahina ng Xaero's Minimap sa CurseForge",
        "minimap.gui.about": "Tungkol",
        "minimap.gui.settingsTitle": "Mga Setting ng Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "The End",
        "minimap.gui.dimension.unknown": "Hindi Kilalang Dimensyon",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "hi_IN": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap के बारे में",
        "minimap.about.intro": (
            "thexaero द्वारा बनाया गया Xaero's Minimap, Eaglercraft 1.8.8 के लिए मूल (native) रूप में पोर्ट किया गया। "
            "यह बिना Forge मॉड या बाहरी मैप फ़ाइल के सीधे क्लाइंट के भीतर चलता है।"
        ),
        "minimap.about.features": "मैप और रडार",
        "minimap.about.features.body": (
            "भूभाग की गहराई और ढलान, बायोम रंग, स्वचालित गुफा मैप, चंक ग्रिड, स्लाइम चंक, लाइट "
            "ओवरले और कॉन्फ़िगर करने योग्य एंटिटी रडार वाला चौकोर या घूमने वाला गोल मिनीमैप। "
            "मैप टाइलें मेमोरी में कैश होती हैं और वैकल्पिक रूप से ब्राउज़र के वर्चुअल फ़ाइल सिस्टम में सहेजी जाती हैं।"
        ),
        "minimap.about.keys": "डिफ़ॉल्ट कुंजियाँ",
        "minimap.about.keys.body": (
            "Y ये सेटिंग्स खोलता है। Z दबाए रखने से मिनीमैप बड़ा होता है। I और O से ज़ूम होता है। "
            "B नया वेपॉइंट बनाता है, Numpad + तुरंत बनाता है (झुकने पर अस्थायी) और U सूची खोलता है। "
            "सभी कुंजियाँ नियंत्रण → Xaero's Minimap में बदली जा सकती हैं।"
        ),
        "minimap.about.waypoints": "वेपॉइंट और सब-वर्ल्ड",
        "minimap.about.waypoints.body": (
            "वेपॉइंट मैप पर और दुनिया में प्रकाश किरणों के रूप में दिखते हैं, स्वचालित डेथपॉइंट और "
            "नेदर/ओवरवर्ल्ड 1:8 निर्देशांक रूपांतरण के साथ। सिंगलप्लेयर एक सब-वर्ल्ड उपयोग करता है; "
            "सर्वर स्वचालित सब-वर्ल्ड से शुरू होते हैं जो दूर टेलीपोर्ट होने पर अलग हो जाता है। "
            "वैश्विक वेपॉइंट के लिए सब-वर्ल्ड पर Ctrl+क्लिक करें।"
        ),
        "minimap.about.fairplay": "फेयर-प्ले और सर्वर नियम",
        "minimap.about.fairplay.body": (
            "सर्वर चैट में मानक Xaero fair-play कोड से सुविधाएँ सीमित कर सकते हैं: fair-play "
            "नेदर के बाहर रडार और गुफा मैप बंद कर देता है, और no-minimap मिनीमैप को पूरी तरह छिपा देता है। "
            "सेफ मोड वही सीमाएँ स्वयं पर लागू करता है।"
        ),
        "minimap.about.port": "इस पोर्ट के बारे में",
        "minimap.about.port.body": (
            "Minecraft 1.8.8 के Xaero's Minimap से प्रेरित Eaglercraft 1.8.8 (TeaVM और डेस्कटॉप LWJGL) "
            "के लिए मूल Java पोर्ट। यह thexaero से संबद्ध नहीं है। कुछ मॉड-विशेष एकीकरण "
            "(World Map सिंक, सर्वर टेलीपोर्ट प्लगइन, ट्रैक किए गए खिलाड़ी) उपलब्ध नहीं हैं; टेलीपोर्ट चैट कमांड का उपयोग करता है।"
        ),
        "minimap.about.footer": "मूल मॉड: thexaero। मूल अनुवाद CC0 1.0 (पब्लिक डोमेन) के अंतर्गत।",
        "minimap.about.openLink": "CurseForge पेज",
        "minimap.about.openLink.tooltip": "CurseForge पर मूल Xaero's Minimap पेज खोलें",
        "minimap.gui.about": "परिचय",
        "minimap.gui.settingsTitle": "Xaero's Minimap सेटिंग्स",
        "minimap.gui.optionsButton": "मिनीमैप...",
        "minimap.gui.videoSettingsEntry": "मिनीमैप...",
        "minimap.gui.dimension.overworld": "ओवरवर्ल्ड",
        "minimap.gui.dimension.nether": "नेदर",
        "minimap.gui.dimension.end": "द एंड",
        "minimap.gui.dimension.unknown": "अज्ञात आयाम",
        "minimap.gui.subworld.auto": "ऑटो",
        "minimap.gui.subworld.spawn": "स्पॉन",
    },
    "ar_SA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "حول Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap من تطوير thexaero، منقولة أصلياً إلى Eaglercraft 1.8.8. "
            "تعمل داخل العميل مباشرة دون الحاجة إلى مود Forge أو ملفات خريطة خارجية."
        ),
        "minimap.about.features": "الخريطة والرادار",
        "minimap.about.features.body": (
            "خريطة مصغرة مربعة أو دائرية دوارة مع عمق التضاريس والمنحدرات وألوان المناطق الحيوية "
            "وخرائط الكهوف التلقائية وشبكة القطع (Chunks) وقطع السلايم وطبقة الإضاءة ورادار كيانات "
            "قابل للتخصيص. تُحفظ مربعات الخريطة في الذاكرة واختيارياً في نظام الملفات الافتراضي للمتصفح."
        ),
        "minimap.about.keys": "أزرار التحكم الافتراضية",
        "minimap.about.keys.body": (
            "Y يفتح هذه الإعدادات. استمر بالضغط على Z لتكبير الخريطة. I و O للتقريب والتبعيد. "
            "B ينشئ نقطة علام جديدة، و Numpad + ينشئها فوراً (مع الانحناء لنقطة مؤقتة)، "
            "و U يفتح القائمة. يمكن تغيير جميع الأزرار من عناصر التحكم ← Xaero's Minimap."
        ),
        "minimap.about.waypoints": "نقاط العلام والعوالم الفرعية",
        "minimap.about.waypoints.body": (
            "تظهر نقاط العلام على الخريطة وكأعمدة ضوئية في العالم، مع نقاط موت تلقائية وتحويل "
            "الإحداثيات بنسبة 1:8 بين النذر والعالم العلوي. يستخدم اللعب الفردي عالماً فرعياً واحداً؛ "
            "وتبدأ الخوادم بعالم فرعي تلقائي ينقسم عند الانتقال بعيداً. Ctrl+نقر على العالم الفرعي يدير النقاط العامة."
        ),
        "minimap.about.fairplay": "اللعب النزيه وقواعد الخادم",
        "minimap.about.fairplay.body": (
            "يمكن للخوادم تقييد الميزات عبر رموز fair-play القياسية من Xaero في الدردشة: "
            "يعطّل fair-play الرادار وخرائط الكهوف خارج النذر، ويخفي no-minimap الخريطة بالكامل. "
            "يطبّق الوضع الآمن القيود نفسها على نفسك طوعاً."
        ),
        "minimap.about.port": "حول هذه النسخة",
        "minimap.about.port.body": (
            "نسخة Java أصلية لـ Eaglercraft 1.8.8 (TeaVM و LWJGL لسطح المكتب)، مستوحاة من "
            "Xaero's Minimap لـ Minecraft 1.8.8. غير تابعة لـ thexaero. بعض تكاملات المود "
            "(مزامنة World Map وإضافات الانتقال وتتبع اللاعبين) غير متوفرة؛ يستخدم الانتقال أوامر الدردشة."
        ),
        "minimap.about.footer": "المود الأصلي من thexaero. الترجمات الأصلية بترخيص CC0 1.0 (ملك عام).",
        "minimap.about.openLink": "صفحة CurseForge",
        "minimap.about.openLink.tooltip": "فتح صفحة Xaero's Minimap الأصلية على CurseForge",
        "minimap.gui.about": "حول",
        "minimap.gui.settingsTitle": "إعدادات Xaero's Minimap",
        "minimap.gui.optionsButton": "الخريطة المصغرة...",
        "minimap.gui.videoSettingsEntry": "الخريطة...",
        "minimap.gui.dimension.overworld": "العالم العلوي",
        "minimap.gui.dimension.nether": "النذر",
        "minimap.gui.dimension.end": "النهاية",
        "minimap.gui.dimension.unknown": "بُعد غير معروف",
        "minimap.gui.subworld.auto": "تلقائي",
        "minimap.gui.subworld.spawn": "نقطة البداية",
    },
    "he_IL": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "אודות Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap של thexaero, הועבר באופן מובנה ל-Eaglercraft 1.8.8. "
            "המוד פועל ישירות בתוך הלקוח ללא Forge או קובץ מפה חיצוני."
        ),
        "minimap.about.features": "מפה ומכ\"ם",
        "minimap.about.features.body": (
            "מיני-מפה מרובעת או עגולה מסתובבת עם עומק פני השטח ומדרונות, צבעי ביומים, מפות "
            "מערות אוטומטיות, רשת צ'אנקים, צ'אנקים של סליימים, שכבת תאורה ומכ\"ם ישויות "
            "ניתן להתאמה. אריחי המפה נשמרים בזיכרון ולפי בחירה במערכת הקבצים הווירטואלית של הדפדפן."
        ),
        "minimap.about.keys": "מקשי ברירת מחדל",
        "minimap.about.keys.body": (
            "Y פותח הגדרות אלו. החזק Z להגדלת המפה. I ו-O לזום. B יוצר נקודת ציון, "
            "Numpad + יוצר מיד (בשחיה לזמנית) ו-U פותח את הרשימה. ניתן לשנות את כל המקשים "
            "בפקדים ← Xaero's Minimap."
        ),
        "minimap.about.waypoints": "נקודות ציון ותת-עולמות",
        "minimap.about.waypoints.body": (
            "נקודות הציון מופיעות על המפה וכקרני אור בעולם, עם נקודות מוות אוטומטיות והמרת "
            "קואורדינטות 1:8 בין הנת'ר לעולם העליון. במשחק יחיד יש תת-עולם אחד; בשרתים מתחילים "
            "בתת-עולם אוטומטי שמתפצל לאחר שיגור רחוק. Ctrl+לחיצה על תת-עולם מנהלת נקודות גלובליות."
        ),
        "minimap.about.fairplay": "משחק הוגן וכללי שרת",
        "minimap.about.fairplay.body": (
            "שרתים יכולים להגביל תכונות באמצעות קודי fair-play תקניים של Xaero בצ'אט: "
            "fair-play משבית מכ\"ם ומערות מחוץ לנת'ר, ו-no-minimap מסתיר את המפה לגמרי. "
            "מצב בטוח מחיל עליך את אותן מגבלות מרצונך."
        ),
        "minimap.about.port": "אודות גרסה זו",
        "minimap.about.port.body": (
            "גרסת Java מובנית עבור Eaglercraft 1.8.8 (TeaVM ו-LWJGL למחשב), בהשראת Xaero's "
            "Minimap עבור Minecraft 1.8.8. אינה קשורה ל-thexaero. חלק מהאינטגרציות הייחודיות "
            "(סנכרון World Map, תוספי שיגור בשרת, שחקנים במעקב) אינן זמינות; השיגור משתמש בפקודות צ'אט."
        ),
        "minimap.about.footer": "המוד המקורי מאת thexaero. התרגומים המקוריים ברישיון CC0 1.0.",
        "minimap.about.openLink": "עמוד CurseForge",
        "minimap.about.openLink.tooltip": "פתיחת עמוד Xaero's Minimap המקורי ב-CurseForge",
        "minimap.gui.about": "אודות",
        "minimap.gui.settingsTitle": "הגדרות Xaero's Minimap",
        "minimap.gui.optionsButton": "מיני-מפה...",
        "minimap.gui.videoSettingsEntry": "מיני-מפה...",
        "minimap.gui.dimension.overworld": "העולם העליון",
        "minimap.gui.dimension.nether": "הנת'ר",
        "minimap.gui.dimension.end": "האנד",
        "minimap.gui.dimension.unknown": "מימד לא ידוע",
        "minimap.gui.subworld.auto": "אוטומטי",
        "minimap.gui.subworld.spawn": "נקודת התחלה",
    },
    "fa_IR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "درباره Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap ساخته thexaero که به‌صورت بومی به Eaglercraft 1.8.8 منتقل شده است. "
            "بدون نیاز به ماد Forge یا فایل نقشه خارجی مستقیماً داخل کلاینت اجرا می‌شود."
        ),
        "minimap.about.features": "نقشه و رادار",
        "minimap.about.features.body": (
            "مینی‌مپ مربعی یا دایره‌ای چرخان با عمق زمین و شیب‌ها، رنگ بایوم‌ها، نقشه خودکار "
            "غارها، شبکه چانک‌ها، چانک‌های اسلایم، لایه نور و رادار قابل تنظیم موجودات. "
            "کاشی‌های نقشه در حافظه و در صورت تمایل در فایل‌سیستم مجازی مرورگر ذخیره می‌شوند."
        ),
        "minimap.about.keys": "کلیدهای پیش‌فرض",
        "minimap.about.keys.body": (
            "Y این تنظیمات را باز می‌کند. نگه داشتن Z نقشه را بزرگ می‌کند. I و O زوم می‌کنند. "
            "B یک نقطه راه می‌سازد، Numpad + فوراً می‌سازد (با خم شدن موقت) و U فهرست را باز "
            "می‌کند. همه کلیدها در بخش کنترل‌ها قابل تغییرند."
        ),
        "minimap.about.waypoints": "نقاط راه و زیرجهان‌ها",
        "minimap.about.waypoints.body": (
            "نقاط راه روی نقشه و به‌صورت ستون نور در جهان دیده می‌شوند، با نقاط مرگ خودکار و "
            "تبدیل مختصات ۱:۸ بین ندر و اورورلد. حالت تک‌نفره یک زیرجهان دارد؛ سرورها با زیرجهان "
            "خودکار شروع می‌شوند که پس از تله‌پورت دور جدا می‌شود. Ctrl+کلیک روی زیرجهان نقاط سراسری را مدیریت می‌کند."
        ),
        "minimap.about.fairplay": "بازی منصفانه و قوانین سرور",
        "minimap.about.fairplay.body": (
            "سرورها می‌توانند با کدهای استاندارد fair-play ماد Xaero در چت امکانات را محدود کنند: "
            "fair-play رادار و غارهای بیرون ندر را خاموش می‌کند و no-minimap کل نقشه را پنهان "
            "می‌کند. حالت امن همین محدودیت‌ها را داوطلبانه روی شما اعمال می‌کند."
        ),
        "minimap.about.port": "درباره این پورت",
        "minimap.about.port.body": (
            "پورت بومی Java برای Eaglercraft 1.8.8 (TeaVM و LWJGL دسکتاپ)، الهام‌گرفته از "
            "Xaero's Minimap برای Minecraft 1.8.8. وابسته به thexaero نیست. برخی یکپارچگی‌های "
            "اختصاصی ماد (همگام‌سازی World Map، افزونه‌های تله‌پورت سرور، بازیکنان ردیابی‌شده) "
            "موجود نیست؛ تله‌پورت از دستورهای چت استفاده می‌کند."
        ),
        "minimap.about.footer": "ماد اصلی از thexaero. ترجمه‌های اصلی تحت مجوز CC0 1.0.",
        "minimap.about.openLink": "صفحه CurseForge",
        "minimap.about.openLink.tooltip": "باز کردن صفحه اصلی Xaero's Minimap در CurseForge",
        "minimap.gui.about": "درباره",
        "minimap.gui.settingsTitle": "تنظیمات Xaero's Minimap",
        "minimap.gui.optionsButton": "مینی‌مپ...",
        "minimap.gui.videoSettingsEntry": "مینی‌مپ...",
        "minimap.gui.dimension.overworld": "اورورلد",
        "minimap.gui.dimension.nether": "ندر",
        "minimap.gui.dimension.end": "اِند",
        "minimap.gui.dimension.unknown": "بُعد ناشناخته",
        "minimap.gui.subworld.auto": "خودکار",
        "minimap.gui.subworld.spawn": "نقطه شروع",
    },
    "az_AZ": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap haqqında",
        "minimap.about.intro": (
            "thexaero tərəfindən yaradılmış Xaero's Minimap Eaglercraft 1.8.8 üçün yerli olaraq köçürülüb. "
            "Forge modu və ya xarici xəritə faylı olmadan birbaşa klientdə işləyir."
        ),
        "minimap.about.features": "Xəritə və Radar",
        "minimap.about.features.body": (
            "Relyef dərinliyi və yamaçları, biom rəngləri, avtomatik mağara xəritələri, çank "
            "toru, slaym çankları, işıq qatı və tənzimlənən obyekt radarı olan kvadrat və ya "
            "fırlanan dairəvi minixəritə. Xəritə hissələri yaddaşda və istəyə görə brauzerin "
            "virtual fayl sistemində saxlanılır."
        ),
        "minimap.about.keys": "Standart Düymələr",
        "minimap.about.keys.body": (
            "Y bu parametrləri açır. Z-ni basılı saxlamaq xəritəni böyüdür. I və O yaxınlaşdırır "
            "və uzaqlaşdırır. B yol nöqtəsi yaradır, Numpad + dərhal yaradır (əyilərkən müvəqqəti) "
            "və U siyahını açır. Bütün düymələr İdarəetmə bölməsində dəyişilə bilər."
        ),
        "minimap.about.waypoints": "Yol Nöqtələri və Alt Dünyalar",
        "minimap.about.waypoints.body": (
            "Yol nöqtələri xəritədə və dünyada işıq şüaları kimi görünür, avtomatik ölüm "
            "nöqtələri və Nether/Overworld arasında 1:8 koordinat çevirməsi ilə. Tək oyunçulu "
            "rejim bir alt dünya istifadə edir; serverlər uzaq teleportdan sonra bölünən avtomatik "
            "alt dünya ilə başlayır. Alt Dünyaya Ctrl+klik qlobal nöqtələri idarə edir."
        ),
        "minimap.about.fairplay": "Ədalətli Oyun və Server Qaydaları",
        "minimap.about.fairplay.body": (
            "Serverlər söhbətdəki standart Xaero fair-play kodları ilə funksiyaları məhdudlaşdıra "
            "bilər: fair-play Netherdən kənarda radarı və mağaraları söndürür, no-minimap isə "
            "minixəritəni tamamilə gizlədir. Təhlükəsiz Rejim eyni məhdudiyyətləri özünüzə tətbiq edir."
        ),
        "minimap.about.port": "Bu Port Haqqında",
        "minimap.about.port.body": (
            "Minecraft 1.8.8 üçün Xaero's Minimap-dən ilhamlanan Eaglercraft 1.8.8 (TeaVM və "
            "masaüstü LWJGL) üçün yerli Java portudur. thexaero ilə əlaqəli deyil. Bəzi mod "
            "inteqrasiyaları (World Map sinxronizasiyası, server teleport plaginləri, izlənən "
            "oyunçular) mövcud deyil; teleportasiya söhbət əmrlərindən istifadə edir."
        ),
        "minimap.about.footer": "Orijinal mod: thexaero. Orijinal tərcümələr CC0 1.0 lisenziyası altındadır.",
        "minimap.about.openLink": "CurseForge səhifəsi",
        "minimap.about.openLink.tooltip": "Orijinal Xaero's Minimap CurseForge səhifəsini aç",
        "minimap.gui.about": "Haqqında",
        "minimap.gui.settingsTitle": "Xaero's Minimap parametrləri",
        "minimap.gui.optionsButton": "Minixəritə...",
        "minimap.gui.videoSettingsEntry": "Minixəritə...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Naməlum Ölçü",
        "minimap.gui.subworld.auto": "Avto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "ka_GE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap-ის შესახებ",
        "minimap.about.intro": (
            "thexaero-ს Xaero's Minimap, ნატიურად გადატანილი Eaglercraft 1.8.8-ზე. "
            "მუშაობს პირდაპირ კლიენტში Forge მოდისა და გარე რუკის ფაილების გარეშე."
        ),
        "minimap.about.features": "რუკა და რადარი",
        "minimap.about.features.body": (
            "კვადრატული ან მბრუნავი წრიული მინირუკა რელიეფის სიღრმითა და ფერდობებით, ბიომების "
            "ფერებით, მღვიმეების ავტომატური რუკებით, ჩანკების ბადით, სლაიმ ჩანკებით, "
            "განათების ფენითა და არსებების რეგულირებადი რადარით. რუკის ფრაგმენტები ინახება "
            "მეხსიერებაში და სურვილისამებრ ბრაუზერის ვირტუალურ ფაილურ სისტემაში."
        ),
        "minimap.about.keys": "ნაგულისხმევი ღილაკები",
        "minimap.about.keys.body": (
            "Y ხსნის ამ პარამეტრებს. დააჭირეთ Z რუკის გასადიდებლად. I და O აცვლის მასშტაბს. "
            "B ქმნის საყრდენ წერტილს, Numpad + მყისიერად (დაჩოქილი — დროებითს), ხოლო U ხსნის "
            "სიას. ყველა ღილაკის შეცვლა მართვაში შეიძლება."
        ),
        "minimap.about.waypoints": "საყრდენი წერტილები და ქვესამყაროები",
        "minimap.about.waypoints.body": (
            "წერტილები ჩანს რუკაზე და სამყაროში სინათლის სხივებად, ავტომატური სიკვდილის "
            "წერტილებითა და 1:8 გადაანგარიშებით ნეზერსა და Overworld-ს შორის. მარტოთა თამაში "
            "ერთ ქვესამყაროს იყენებს; სერვერები იწყება ავტომატურით, რომელიც შორს ტელეპორტაციის "
            "შემდეგ იყოფა. Ctrl+დაწკაპუნება ქვესამყაროზე გლობალურ წერტილებს მართავს."
        ),
        "minimap.about.fairplay": "სამართლიანი თამაში და სერვერის წესები",
        "minimap.about.fairplay.body": (
            "სერვერებს შეუძლიათ ფუნქციების შეზღუდვა Xaero fair-play კოდებით ჩატში: fair-play "
            "თიშავს რადარსა და მღვიმეებს ნეზერის გარეთ, ხოლო no-minimap მთლიანად მალავს რუკას. "
            "უსაფრთხო რეჟიმი იგივე შეზღუდვებს ნებაყოფლობით აყენებს."
        ),
        "minimap.about.port": "ამ პორტის შესახებ",
        "minimap.about.port.body": (
            "ნატიური Java პორტი Eaglercraft 1.8.8-სთვის (TeaVM და LWJGL კომპიუტერისთვის), "
            "შთაგონებული Minecraft 1.8.8-ის Xaero's Minimap-ით. არ არის დაკავშირებული thexaero-სთან. "
            "მოდის ზოგიერთი ინტეგრაცია (World Map, ტელეპორტაციის მოდულები, თვალყურის დევნებული "
            "მოთამაშეები) მიუწვდომელია; ტელეპორტაცია ჩატის ბრძანებებს იყენებს."
        ),
        "minimap.about.footer": "ორიგინალური მოდი: thexaero. ორიგინალური თარგმანები CC0 1.0 ლიცენზიით.",
        "minimap.about.openLink": "CurseForge გვერდი",
        "minimap.about.openLink.tooltip": "ორიგინალური Xaero's Minimap გვერდის გახსნა CurseForge-ზე",
        "minimap.gui.about": "შესახებ",
        "minimap.gui.settingsTitle": "Xaero's Minimap პარამეტრები",
        "minimap.gui.optionsButton": "მინირუკა...",
        "minimap.gui.videoSettingsEntry": "მინირუკა...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "ნეზერი",
        "minimap.gui.dimension.end": "ენდი",
        "minimap.gui.dimension.unknown": "უცნობი განზომილება",
        "minimap.gui.subworld.auto": "ავტო",
        "minimap.gui.subworld.spawn": "სპავნი",
    },
    "hy_AM": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap-ի մասին",
        "minimap.about.intro": (
            "thexaero-ի Xaero's Minimap-ը՝ բնիկորեն տեղափոխված Eaglercraft 1.8.8-ի համար։ "
            "Աշխատում է անմիջապես հաճախորդի ներսում՝ առանց Forge մոդի կամ արտաքին քարտեզի ֆայլերի։"
        ),
        "minimap.about.features": "Քարտեզ և ռադար",
        "minimap.about.features.body": (
            "Քառակուսի կամ պտտվող կլոր փոքրաքարտեզ՝ ռելիեֆի խորությամբ ու լանջերով, բիոմների "
            "գույներով, քարանձավների ինքնաշխատ քարտեզներով, չանկերի ցանցով, լորձի չանկերով, "
            "լուսավորության շերտով և կարգավորվող էակների ռադարով։ Քարտեզի կտորները պահվում են "
            "հիշողության մեջ և ցանկության դեպքում՝ դիտարկչի վիրտուալ ֆայլային համակարգում։"
        ),
        "minimap.about.keys": "Լռելյայն ստեղներ",
        "minimap.about.keys.body": (
            "Y-ը բացում է այս կարգավորումները։ Պահեք Z-ը քարտեզը մեծացնելու համար։ I-ը և O-ը "
            "փոխում են մասշտաբը։ B-ն ստեղծում է կետ, Numpad +-ը՝ անմիջապես (սողալիս՝ ժամանակավոր), "
            "իսկ U-ն բացում է ցանկը։ Բոլոր ստեղները կարելի է փոխել Կառավարում բաժնում։"
        ),
        "minimap.about.waypoints": "Կետեր և ենթաաշխարհներ",
        "minimap.about.waypoints.body": (
            "Կետերը երևում են քարտեզի վրա և որպես լույսի ճառագայթներ աշխարհում՝ մահվան ինքնաշխատ "
            "կետերով և Նեզերի/Overworld-ի 1:8 վերահաշվարկով։ Միայնակ խաղն օգտագործում է մեկ "
            "ենթաաշխարհ. սերվերները սկսում են ինքնաշխատից, որը բաժանվում է հեռու հեռատեղափոխությունից հետո։ "
            "Ctrl+սեղմումը Ենթաաշխարհի վրա կառավարում է գլոբալ կետերը։"
        ),
        "minimap.about.fairplay": "Ազնիվ խաղ և սերվերի կանոններ",
        "minimap.about.fairplay.body": (
            "Սերվերները կարող են սահմանափակել հնարավորությունները զրույցում Xaero fair-play "
            "կոդերով. fair-play-ը անջատում է ռադարն ու քարանձավները Նեզերից դուրս, իսկ no-minimap-ը "
            "ամբողջությամբ թաքցնում է քարտեզը։ Անվտանգ ռեժիմը կամավոր կիրառում է նույն սահմանափակումները։"
        ),
        "minimap.about.port": "Այս տեղափոխման մասին",
        "minimap.about.port.body": (
            "Բնիկ Java տեղափոխում Eaglercraft 1.8.8-ի համար (TeaVM և LWJGL համակարգչի համար), "
            "ոգեշնչված Minecraft 1.8.8-ի Xaero's Minimap-ից։ Կապված չէ thexaero-ի հետ։ Մոդի "
            "որոշ ինտեգրումներ (World Map, հեռատեղափոխության հավելումներ, հետևվող խաղացողներ) "
            "հասանելի չեն. հեռատեղափոխությունն օգտագործում է զրույցի հրամաններ։"
        ),
        "minimap.about.footer": "Բնօրինակ մոդը՝ thexaero։ Բնօրինակ թարգմանությունները՝ CC0 1.0 արտոնագրով։",
        "minimap.about.openLink": "CurseForge էջ",
        "minimap.about.openLink.tooltip": "Բացել Xaero's Minimap-ի բնօրինակ էջը CurseForge-ում",
        "minimap.gui.about": "Մասին",
        "minimap.gui.settingsTitle": "Xaero's Minimap կարգավորումներ",
        "minimap.gui.optionsButton": "Փոքրաքարտեզ...",
        "minimap.gui.videoSettingsEntry": "Փոքրաքարտեզ...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Նեզեր",
        "minimap.gui.dimension.end": "Էնդ",
        "minimap.gui.dimension.unknown": "Անհայտ չափում",
        "minimap.gui.subworld.auto": "Ավտո",
        "minimap.gui.subworld.spawn": "Սպաուն",
    },
})

ABOUT_I18N.update({
    "ca_ES": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Quant a Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portat de manera nativa a Eaglercraft 1.8.8. "
            "Funciona dins del client sense cap mod de Forge ni fitxers de mapa externs."
        ),
        "minimap.about.features": "Mapa i radar",
        "minimap.about.features.body": (
            "Minimapa quadrat o circular giratori amb profunditat del terreny i pendents, "
            "colors de bioma, mapes de coves automàtics, graella de chunks, chunks de llims, "
            "capa de llum i radar d'entitats configurable. Les tessel·les es desen a la memòria "
            "cau i, opcionalment, al sistema de fitxers virtual del navegador."
        ),
        "minimap.about.keys": "Tecles per defecte",
        "minimap.about.keys.body": (
            "Y obre aquesta configuració. Mantén Z per ampliar el minimapa. I i O fan zoom. "
            "B crea un waypoint, + del teclat numèric en crea un a l'instant (ajupit per a un "
            "de temporal) i U obre la llista. Totes les tecles es poden canviar a Controls."
        ),
        "minimap.about.waypoints": "Waypoints i submons",
        "minimap.about.waypoints.body": (
            "Els waypoints apareixen al mapa i com a raigs de llum al món, amb punts de mort "
            "automàtics i conversió 1:8 entre el Nether i l'Overworld. Un jugador utilitza un "
            "sol submón; els servidors comencen en un d'automàtic que es divideix en "
            "teletransportar-te lluny. Ctrl+clic a Submón gestiona els waypoints globals."
        ),
        "minimap.about.fairplay": "Joc net i regles del servidor",
        "minimap.about.fairplay.body": (
            "Els servidors poden limitar funcions amb els codis fair-play de Xaero al xat: "
            "fair-play desactiva el radar i les coves fora del Nether, i no-minimap amaga "
            "tot el minimapa. El mode segur t'aplica a tu mateix aquests límits."
        ),
        "minimap.about.port": "Quant a aquest port",
        "minimap.about.port.body": (
            "Port natiu en Java per a Eaglercraft 1.8.8 (TeaVM i LWJGL d'escriptori), inspirat "
            "en Xaero's Minimap per a Minecraft 1.8.8. No està afiliat a thexaero. Algunes "
            "integracions del mod (World Map, connectors de teletransport, jugadors seguits) "
            "no estan disponibles; el teletransport fa servir ordres del xat."
        ),
        "minimap.about.footer": "Mod original de thexaero. Traduccions originals sota CC0 1.0.",
        "minimap.about.openLink": "Pàgina de CurseForge",
        "minimap.about.openLink.tooltip": "Obre la pàgina original de Xaero's Minimap a CurseForge",
        "minimap.gui.about": "Quant a",
        "minimap.gui.settingsTitle": "Configuració de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L'End",
        "minimap.gui.dimension.unknown": "Dimensió desconeguda",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Aparició",
    },
    "gl_ES": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Sobre Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portado de xeito nativo a Eaglercraft 1.8.8. "
            "Funciona dentro do cliente sen mod de Forge nin ficheiros de mapa externos."
        ),
        "minimap.about.features": "Mapa e radar",
        "minimap.about.features.body": (
            "Minimapa cadrado ou circular xiratorio con profundidade do terreo e pendente, "
            "cores de bioma, mapas de covas automáticos, grella de chunks, chunks de limos, "
            "capa de luz e radar de entidades configurable. As teselas gárdanse na memoria "
            "caché e, opcionalmente, no sistema de ficheiros virtual do navegador."
        ),
        "minimap.about.keys": "Teclas predefinidas",
        "minimap.about.keys.body": (
            "Y abre estes axustes. Mantén Z para ampliar o minimapa. I e O fan zoom. B crea "
            "un waypoint, + do teclado numérico créao ao intre (agachado para un temporal) "
            "e U abre a lista. Todas as teclas pódense cambiar en Controis."
        ),
        "minimap.about.waypoints": "Waypoints e submundos",
        "minimap.about.waypoints.body": (
            "Os waypoints aparecen no mapa e como raios de luz no mundo, con puntos de morte "
            "automáticos e conversión 1:8 entre o Nether e o Overworld. Un xogador usa un só "
            "submundo; os servidores comezan nun automático que se divide ao teletransportarse "
            "lonxe. Ctrl+clic en Submundo xestiona os waypoints globais."
        ),
        "minimap.about.fairplay": "Xogo limpo e regras do servidor",
        "minimap.about.fairplay.body": (
            "Os servidores poden limitar funcións cos códigos fair-play de Xaero no chat: "
            "fair-play desactiva o radar e as covas fóra do Nether, e no-minimap oculta todo "
            "o minimapa. O modo seguro aplícache eses mesmos límites por túa conta."
        ),
        "minimap.about.port": "Sobre este port",
        "minimap.about.port.body": (
            "Port nativo en Java para Eaglercraft 1.8.8 (TeaVM e LWJGL de escritorio), "
            "inspirado en Xaero's Minimap para Minecraft 1.8.8. Non está afiliado a thexaero. "
            "Algunhas integracións do mod (World Map, engadidos de teletransporte, xogadores "
            "rastrexados) non están dispoñibles; o teletransporte usa ordes do chat."
        ),
        "minimap.about.footer": "Mod orixinal de thexaero. Traducións orixinais baixo CC0 1.0.",
        "minimap.about.openLink": "Páxina de CurseForge",
        "minimap.about.openLink.tooltip": "Abrir a páxina orixinal de Xaero's Minimap en CurseForge",
        "minimap.gui.about": "Sobre",
        "minimap.gui.settingsTitle": "Axustes de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "O End",
        "minimap.gui.dimension.unknown": "Dimensión descoñecida",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Aparición",
    },
    "ast_ES": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Tocante a Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, portáu de mou nativu a Eaglercraft 1.8.8. "
            "Funciona dientro del veceru ensin mod de Forge nin ficheros de mapa esternos."
        ),
        "minimap.about.features": "Mapa y radar",
        "minimap.about.features.body": (
            "Minimapa cuadráu o circular xiratoriu con fondura del terrén y fasteres, colores "
            "de bioma, mapes de cueves automáticos, rexella de chunks, chunks de slime, capa "
            "de lluz y radar d'entidaes configurable. Les texeles guárdense en caché y, si "
            "quies, nel sistema de ficheros virtual del restolador."
        ),
        "minimap.about.keys": "Tecles predeterminaes",
        "minimap.about.keys.body": (
            "Y abre estos axustes. Calca Z p'engrandar el minimapa. I y O faen zoom. B crea un "
            "waypoint, + del tecláu numbéricu créalu al intre (axaxáu pa unu temporal) y U "
            "abre la llista. Toles tecles puen camudase en Controles."
        ),
        "minimap.about.waypoints": "Waypoints y submundos",
        "minimap.about.waypoints.body": (
            "Los waypoints apaecen nel mapa y como rayos de lluz nel mundu, con puntos de "
            "muerte automáticos y conversión 1:8 ente Nether y Overworld. Un xugador usa un "
            "solu submundu; los sirvidores entamen n'unu automáticu que s'estrema al "
            "teleportate lloñe. Ctrl+clic en Submundu xestiona los waypoints globales."
        ),
        "minimap.about.fairplay": "Xuegu llimpiu y regles del sirvidor",
        "minimap.about.fairplay.body": (
            "Los sirvidores puen llendar funciones colos códigos fair-play de Xaero nel chat: "
            "fair-play desactiva'l radar y les cueves fuera del Nether, y no-minimap tapecer "
            "el minimapa dafechu. El mou seguru aplícache eses mesmes llendes por cuenta tuya."
        ),
        "minimap.about.port": "Tocante a esti port",
        "minimap.about.port.body": (
            "Port nativu en Java pa Eaglercraft 1.8.8 (TeaVM y LWJGL d'escritoriu), inspiráu "
            "en Xaero's Minimap pa Minecraft 1.8.8. Nun ta afiliáu a thexaero. Delles "
            "integraciones del mod (World Map, plugins de teleporte, xugadores rastrexaos) "
            "nun tan disponibles; el teleporte usa comandos del chat."
        ),
        "minimap.about.footer": "Mod orixinal de thexaero. Traducciones orixinales baxo CC0 1.0.",
        "minimap.about.openLink": "Páxina de CurseForge",
        "minimap.about.openLink.tooltip": "Abrir la páxina orixinal de Xaero's Minimap en CurseForge",
        "minimap.gui.about": "Tocante a",
        "minimap.gui.settingsTitle": "Axustes de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L'End",
        "minimap.gui.dimension.unknown": "Dimensión desconocida",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Aparición",
    },
    "oc_FR": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "A prepaus de Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap per thexaero, portat nativament sus Eaglercraft 1.8.8. "
            "Fonciona dirèctament dins lo client, sens mòd Forge ni fichièr de mapa extèrne."
        ),
        "minimap.about.features": "Mapa e radar",
        "minimap.about.features.body": (
            "Minimapa carrada o circulara rotativa amb prigondor del terrenh e pendentas, "
            "colors dels biòmas, mapas de baumas automaticas, grasilha de chunks, chunks de "
            "slimes, jaç de lutz e radar d'entitats configurables. Las teulas son mesas en "
            "escon e se pòdon enregistrar dins lo sistèma de fichièrs virtual del navigador."
        ),
        "minimap.about.keys": "Tòcas per defècte",
        "minimap.about.keys.body": (
            "Y dobrís aqueles paramètres. Mantenètz Z per agrandir la minimapa. I e O geran lo "
            "zoom. B crèa un repèra, Pavat numeric + ne crèa un sulpic (aclonhit per un de "
            "temporari) e U dobrís la lista. Totas las tòcas se cambian dins Contraròtles."
        ),
        "minimap.about.waypoints": "Repèras e sosmondes",
        "minimap.about.waypoints.body": (
            "Los repèras apareisson sus la mapa e jos forma de rais de lutz dins lo mond, amb "
            "punts de mòrt automatics e conversion 1:8 entre Nether e Overworld. Lo sol jogaire "
            "utiliza un sosmonde sol; los servidors començan en automatic que se devisa aprèp "
            "una longa teletransportacion. Ctrl+clic sus Sosmonde gerís los repèras globals."
        ),
        "minimap.about.fairplay": "Fair-play e règlas del servidor",
        "minimap.about.fairplay.body": (
            "Los servidors pòdon limitar las foncions amb los còdis fair-play Xaero dins la "
            "discutida: fair-play desactiva lo radar e las baumas fòra del Nether, e no-minimap "
            "amaga tota la minimapa. Lo mòde segur vos aplica meteisses aqueles limits."
        ),
        "minimap.about.port": "A prepaus d'aqueste portatge",
        "minimap.about.port.body": (
            "Portatge Java natiu per Eaglercraft 1.8.8 (TeaVM e LWJGL burèu), inspirat de "
            "Xaero's Minimap per Minecraft 1.8.8. Pas afiliat a thexaero. D'unas integracions "
            "del mòd (World Map, plugins de teletransportacion, jogaires seguits) mancan; "
            "la teletransportacion utiliza de comandas de discutida."
        ),
        "minimap.about.footer": "Mòd original per thexaero. Reviradas originalas jos CC0 1.0.",
        "minimap.about.openLink": "Pagina CurseForge",
        "minimap.about.openLink.tooltip": "Dobrir la pagina originala de Xaero's Minimap sus CurseForge",
        "minimap.gui.about": "A prepaus",
        "minimap.gui.settingsTitle": "Paramètres de Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L'End",
        "minimap.gui.dimension.unknown": "Dimension desconeguda",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Aparicion",
    },
    "af_ZA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Oor Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap deur thexaero, inheems oorgeplaas na Eaglercraft 1.8.8. "
            "Dit loop regstreeks in die kliënt sonder 'n Forge-mod of eksterne kaartlêer."
        ),
        "minimap.about.features": "Kaart & Radar",
        "minimap.about.features.body": (
            "Vierkantige of draaiende ronde minikaart met terreindiepte en hange, bioomkleure, "
            "outomatiese grotkaarte, chunk-rooster, slym-chunks, lig-oortrek en 'n instelbare "
            "entiteitsradar. Kaartteëls word in die geheue en opsioneel in die blaaier se "
            "virtuele lêerstelsel gestoor."
        ),
        "minimap.about.keys": "Versteksleutels",
        "minimap.about.keys.body": (
            "Y maak hierdie instellings oop. Hou Z om die minikaart te vergroot. I en O zoem "
            "in en uit. B skep 'n wegpunt, Numpad + dadelik (sluip vir tydelik) en U maak die "
            "lys oop. Alle sleutels kan onder Kontroles verander word."
        ),
        "minimap.about.waypoints": "Wegpunte & Onderwêrelde",
        "minimap.about.waypoints.body": (
            "Wegpunte verskyn op die kaart en as ligstrale in die wêreld, met outomatiese "
            "doodspunte en 1:8-omskakeling tussen Nether en Overworld. Enkelspeler gebruik een "
            "onderwêreld; bedieners begin in 'n outomatiese een wat ná ver teleportasie verdeel. "
            "Ctrl+klik op Onderwêreld bestuur globale wegpunte."
        ),
        "minimap.about.fairplay": "Fair-play & Bedienerreëls",
        "minimap.about.fairplay.body": (
            "Bedieners kan funksies beperk met Xaero fair-play-kodes in die klets: fair-play "
            "skakel radar en grotte buite die Nether af, en no-minimap versteek die hele "
            "minikaart. Veilige modus pas dieselfde perke vrywillig op jouself toe."
        ),
        "minimap.about.port": "Oor Hierdie Poort",
        "minimap.about.port.body": (
            "'n Inheemse Java-poort vir Eaglercraft 1.8.8 (TeaVM en lessenaar-LWJGL), geïnspireer "
            "deur Xaero's Minimap vir Minecraft 1.8.8. Nie geaffilieerd met thexaero nie. "
            "Sekere mod-integrasies (World Map, teleport-inproppes, nagespoorde spelers) "
            "ontbreek; teleportasie gebruik kletsopdragte."
        ),
        "minimap.about.footer": "Oorspronklike mod deur thexaero. Oorspronklike vertalings onder CC0 1.0.",
        "minimap.about.openLink": "CurseForge-bladsy",
        "minimap.about.openLink.tooltip": "Maak die oorspronklike Xaero's Minimap-bladsy op CurseForge oop",
        "minimap.gui.about": "Oor",
        "minimap.gui.settingsTitle": "Xaero's Minimap-instellings",
        "minimap.gui.optionsButton": "Minikaart...",
        "minimap.gui.videoSettingsEntry": "Minikaart...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Die End",
        "minimap.gui.dimension.unknown": "Onbekende dimensie",
        "minimap.gui.subworld.auto": "Outo",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "lb_LU": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Iwwer Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap vum thexaero, nativ op Eaglercraft 1.8.8 portéiert. "
            "Et leeft direkt am Client ouni Forge-Mod oder extern Kaartendatei."
        ),
        "minimap.about.features": "Kaart & Radar",
        "minimap.about.features.body": (
            "Quadratesch oder rotéierend ronn Minimap mat Terréngsdéift a Pisten, Biomfaarwen, "
            "automatesche Hielekaarten, Chunk-Gitter, Slime-Chunks, Liicht-Overlay an engem "
            "astellbarem Entitéiten-Radar. Kaartendeeler ginn am Späicher an optional am "
            "virtuelle Fichiersystem vum Browser gespäichert."
        ),
        "minimap.about.keys": "Standardtasten",
        "minimap.about.keys.body": (
            "Y mécht dës Astellungen op. Z gedréckt halen vergréissert d'Minimap. I an O "
            "zoomen eran an eraus. B mécht ee Wegpunkt, Numpad + direkt (schleiche fir "
            "temporär) an U mécht d'Lëscht op. All Tasten ënner Steierung ännerbar."
        ),
        "minimap.about.waypoints": "Wegpunkten & Ënnerwelten",
        "minimap.about.waypoints.body": (
            "Wegpunkte gesäit een op der Kaart an als Liichtstrale an der Welt, mat "
            "automateschen Doudespunkten an 1:8-Ëmrechnung tëschent Nether an Overworld. "
            "Singleplayer huet eng Ënnerwelt; Servere fänken automatesch un a deelen sech no "
            "wäiten Teleports. Ctrl+Klick op Ënnerwelt geréiert global Wegpunkten."
        ),
        "minimap.about.fairplay": "Fair-Play & Serverregelen",
        "minimap.about.fairplay.body": (
            "Servere kënnen Funktioune mat Xaero Fair-Play-Coden am Chat limitéieren: "
            "fair-play schalt Radar an Hielen ausserhalb vum Nether aus, no-minimap verstoppt "
            "d'Kaart ganz. De séchere Modus uwenden déi selwecht Limiten fräiwëlleg."
        ),
        "minimap.about.port": "Iwwer dëse Port",
        "minimap.about.port.body": (
            "En native Java-Port fir Eaglercraft 1.8.8 (TeaVM an Desktop-LWJGL), inspiréiert "
            "vu Xaero's Minimap fir Minecraft 1.8.8. Net verbonne mat thexaero. Verschidde "
            "Mod-Integratiounen (World Map, Teleport-Plugins, verfollegt Spiller) feelen; "
            "Teleports benotze Chat-Kommandoen."
        ),
        "minimap.about.footer": "Original-Mod vum thexaero. Original-Iwwersetzungen ënner CC0 1.0.",
        "minimap.about.openLink": "CurseForge-Säit",
        "minimap.about.openLink.tooltip": "Originalsäit vu Xaero's Minimap op CurseForge opmaachen",
        "minimap.gui.about": "Iwwer",
        "minimap.gui.settingsTitle": "Xaero's Minimap Astellungen",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "D'End",
        "minimap.gui.dimension.unknown": "Onbekannt Dimensioun",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "nds_DE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Över Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap vun thexaero, nativ na Eaglercraft 1.8.8 överdragen. "
            "Löppt direkt in'n Client – ahn Forge-Mod un ahn extern Koortendatei."
        ),
        "minimap.about.features": "Koort & Radar",
        "minimap.about.features.body": (
            "Quadratsche oder dreiende runde Minimap mit Landschapsdeep un Hangen, Biomfarven, "
            "automaatsche Höhlenkoorten, Chunk-Roster, Slime-Chunks, Licht-Overlay un en "
            "instellboren Kreatur-Radar. Koortendeelen warrt in't Spieker un op Wunsch in dat "
            "virtuelle Dateisystem vun den Browser tüschenspiekert."
        ),
        "minimap.about.keys": "Standardtasten",
        "minimap.about.keys.body": (
            "Y maakt disse Instellen op. Z holt vergröttert de Minimap. I un O zoomen rin un "
            "rut. B maakt en Wegpunkt, Numpad + glieks (sluiken för tempörär) un U maakt de "
            "List op. All Tasten laat sik ünner Stüürn ännern."
        ),
        "minimap.about.waypoints": "Wegpunkten & Ünnerweltens",
        "minimap.about.waypoints.body": (
            "Wegpunkten sünd op de Koort un as Lichtstrahlen in de Welt to sehn, mit "
            "automaatsche Doodspunkten un 1:8-Umreken twüschen Nether un Overworld. "
            "Enkelspeler bruukt een Ünnerwelt; Servers fangt automaatsch an un deelt sik bi "
            "wieden Teleports. Ctrl+Klick op Ünnerwelt pleegt globale Wegpunkten."
        ),
        "minimap.about.fairplay": "Fair-Play & Serverregeln",
        "minimap.about.fairplay.body": (
            "Servers köönt Funkschonen mit Xaero-Fair-Play-Kodes in'n Chat ingrenzen: "
            "fair-play schallt Radar un Höhlen buten den Nether ut, no-minimap verstickt de "
            "hele Koort. De seker Modus sett de sülven Grenzen för di sülvs."
        ),
        "minimap.about.port": "Över düssen Port",
        "minimap.about.port.body": (
            "En nativen Java-Port för Eaglercraft 1.8.8 (TeaVM un Desktop-LWJGL), inspireert "
            "vun Xaero's Minimap för Minecraft 1.8.8. Nix mit thexaero to doon. Eenige "
            "Mod-Integratschonen (World Map, Teleport-Plugins, verfolgte Spelers) fehlt; "
            "Teleports bruukt Chat-Befehlen."
        ),
        "minimap.about.footer": "Original-Mod vun thexaero. Original-Översetten ünner CC0 1.0.",
        "minimap.about.openLink": "CurseForge-Siet",
        "minimap.about.openLink.tooltip": "Originalsiet vun Xaero's Minimap op CurseForge opmaken",
        "minimap.gui.about": "Över",
        "minimap.gui.settingsTitle": "Xaero's Minimap Instellen",
        "minimap.gui.optionsButton": "Minimap...",
        "minimap.gui.videoSettingsEntry": "Minimap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Dat Enn",
        "minimap.gui.dimension.unknown": "Unbekannte Dimenschoon",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "cy_GB": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Am Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap gan thexaero, wedi'i bortio'n brodorol i Eaglercraft 1.8.8. "
            "Mae'n rhedeg o fewn y cleient heb fod Forge na ffeil map allanol."
        ),
        "minimap.about.features": "Map a Radar",
        "minimap.about.features.body": (
            "Lleidfap sgwâr neu gylchol cylchdroi gyda dyfnder tirwedd a llethrau, lliwiau "
            "biom, mapiau ogofâu awtomatig, grid darnau (chunks), darnau sleim, haen golau a "
            "radar endidau y gellir ei ffurfweddu. Caiff teils eu storio yn y cof ac yn "
            "dewisol yn system ffeiliau rhithwir y porwr."
        ),
        "minimap.about.keys": "Bysellau Diofyn",
        "minimap.about.keys.body": (
            "Mae Y yn agor y gosodiadau hyn. Dal Z i chwyddo'r lleidfap. Mae I ac O yn chwyddo "
            "mewn ac allan. Mae B yn creu pwynt ffordd, Numpad + ar unwaith (ymguddio am un "
            "dros dro) ac U yn agor y rhestr. Gellir newid pob allwedd dan Reolaethau."
        ),
        "minimap.about.waypoints": "Pwyntiau Ffordd ac Is-fydoedd",
        "minimap.about.waypoints.body": (
            "Mae pwyntiau ffordd yn ymddangos ar y map ac fel pelydrau golau yn y byd, gyda "
            "pwyntiau marwolaeth awtomatig a throsi 1:8 rhwng y Nether a'r Overworld. Mae un "
            "chwaraewr yn defnyddio un is-fyd; mae gweinyddion yn dechrau'n awtomatig ac yn "
            "rhannu ar ôl teleportio bell. Ctrl+clic ar Is-fyd i reoli pwyntiau byd-eang."
        ),
        "minimap.about.fairplay": "Chwarae Teg a Rheolau Gweinydd",
        "minimap.about.fairplay.body": (
            "Gall gweinyddion gyfyngu ar nodweddion gyda chodau fair-play Xaero yn y sgwrs: "
            "mae fair-play yn diffodd radar ac ogofâu y tu allan i'r Nether, ac mae no-minimap "
            "yn cuddio'r lleidfap yn llwyr. Mae Modd Diogel yn gosod yr un cyfyngiadau arnat dy hun."
        ),
        "minimap.about.port": "Am y Portiad Hwn",
        "minimap.about.port.body": (
            "Portiad Java brodorol ar gyfer Eaglercraft 1.8.8 (TeaVM a LWJGL bwrdd gwaith), "
            "wedi'i ysbrydoli gan Xaero's Minimap ar gyfer Minecraft 1.8.8. Heb gysylltiad â "
            "thexaero. Nid yw rhai integreiddiadau (World Map, ategion teleport, chwaraewyr "
            "a olrheinir) ar gael; mae teleportio yn defnyddio gorchmynion sgwrs."
        ),
        "minimap.about.footer": "Mod gwreiddiol gan thexaero. Cyfieithiadau gwreiddiol o dan CC0 1.0.",
        "minimap.about.openLink": "Tudalen CurseForge",
        "minimap.about.openLink.tooltip": "Agor tudalen wreiddiol Xaero's Minimap ar CurseForge",
        "minimap.gui.about": "Am",
        "minimap.gui.settingsTitle": "Gosodiadau Xaero's Minimap",
        "minimap.gui.optionsButton": "Lleidfap...",
        "minimap.gui.videoSettingsEntry": "Lleidfap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Yr End",
        "minimap.gui.dimension.unknown": "Dimensiwn Anhysbys",
        "minimap.gui.subworld.auto": "Awto",
        "minimap.gui.subworld.spawn": "Dechreuad",
    },
    "ga_IE": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Maidir le Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap le thexaero, curtha isteach go dúchais ar Eaglercraft 1.8.8. "
            "Ritheann sé taobh istigh den chliant gan mhod Forge ná comhad léarscáile seachtraí."
        ),
        "minimap.about.features": "Léarscáil & Radhar",
        "minimap.about.features.body": (
            "Mionléarscáil chearnach nó chiorclach rothlach le doimhneacht na tíre agus fánaí, "
            "dathanna bithóim, léarscáileanna uaimheanna uathoibríocha, greille smílíní, "
            "smílíní sleamhain (slime), forleagan solais agus radhar eintiteas inchoigeartaithe. "
            "Stóráiltear tílí sa chuimhne agus roghnach i gcóras comhad fíorúil an bhrabhsálaí."
        ),
        "minimap.about.keys": "Eochracha Réamhshocraithe",
        "minimap.about.keys.body": (
            "Osclaíonn Y na socruithe seo. Coinnigh Z chun an mhionléarscáil a mhéadú. "
            "Zúmálann I agus O. Cruthaíonn B pointe bealaigh, cruthaíonn Numpad + láithreach "
            "é (agus tú ag sciúrseáil le haghaidh ceann sealadach) agus osclaíonn U an liosta. "
            "Is féidir gach eochair a athrú faoi Rialuithe."
        ),
        "minimap.about.waypoints": "Pointí Bealaigh & Fodhomhain",
        "minimap.about.waypoints.body": (
            "Le feiceáil ar an léarscáil agus mar gathanna solais sa domhan iad, le pointí "
            "báis uathoibríocha agus comhshó 1:8 idir an Nether agus Overworld. Úsáideann "
            "aonchluiche fodhomhan amháin; tosaíonn freastalaithe i bhfodhomhan uathoibríoch "
            "a roinneann tar éis teileapórtáil fhada. Ctrl+clic ar Fodhomhan chun pointí domhanda a bhainistiú."
        ),
        "minimap.about.fairplay": "Cluiche Cóir & Rialacha Freastalaí",
        "minimap.about.fairplay.body": (
            "Is féidir le freastalaithe gnéithe a theorannú le cóid fair-play Xaero sa "
            "chomhrá: múchann fair-play an radhar agus na huaimheanna lasmuigh den Nether, "
            "agus folachann no-minimap an mhionléarscáil ar fad. Cuireann an Mód Sábháilte "
            "na teorainneacha céanna i bhfeidhm ort féin."
        ),
        "minimap.about.port": "Maidir leis an bPortáil Seo",
        "minimap.about.port.body": (
            "Portáil dhúchasach Java do Eaglercraft 1.8.8 (TeaVM agus LWJGL deisce), spreagtha "
            "ag Xaero's Minimap do Minecraft 1.8.8. Gan baint le thexaero. Níl roinnt "
            "comhtháthuithe mhod (World Map, breiseáin teileapórtála, imreoirí arna "
            "rianú) ar fáil; úsáideann teileapórtáil orduithe comhrá."
        ),
        "minimap.about.footer": "An mod bunaidh le thexaero. Aistriúcháin bhunaidh faoi CC0 1.0.",
        "minimap.about.openLink": "Lch. CurseForge",
        "minimap.about.openLink.tooltip": "Oscail leathanach bunaidh Xaero's Minimap ar CurseForge",
        "minimap.gui.about": "Maidir leis",
        "minimap.gui.settingsTitle": "Socruithe Xaero's Minimap",
        "minimap.gui.optionsButton": "Mionléarscáil...",
        "minimap.gui.videoSettingsEntry": "Mionléarscáil...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "An End",
        "minimap.gui.dimension.unknown": "Toise Anaithnid",
        "minimap.gui.subworld.auto": "Uath",
        "minimap.gui.subworld.spawn": "Beáil",
    },
})

ABOUT_I18N.update({
    "eu_ES": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap-i buruz",
        "minimap.about.intro": (
            "thexaeroren Xaero's Minimap, Eaglercraft 1.8.8ra natiboki egokituta. "
            "Bezeroaren barruan dabil, Forge modik edo kanpoko mapa fitxategirik gabe."
        ),
        "minimap.about.features": "Mapa eta erradarra",
        "minimap.about.features.body": (
            "Minimapa karratu edo biribil birakaria lurzoruaren sakonera eta maldekin, biomaren "
            "koloreekin, leize-mapa automatikoekin, chunk sarearekin, slime chunkekin, argi "
            "geruzarekin eta entitate-erradar konfiguragarriarekin. Lauzak cachean gordetzen "
            "dira eta, aukeran, arakatzailearen fitxategi-sistema birtualean."
        ),
        "minimap.about.keys": "Lehenetsitako teklak",
        "minimap.about.keys.body": (
            "Y tekla ezarpen hauek irekitzen ditu. Eutsi Zri minimapa handitzeko. I eta O "
            "zooma egiteko. Bk waypoint bat sortzen du, teklatu zenbakizko +k berehala "
            "(makurtuta behin-behinekoa) eta Uk zerrenda irekitzen du. Tekla guztiak "
            "Kontroletan alda daitezke."
        ),
        "minimap.about.waypoints": "Waypointak eta azpimunduak",
        "minimap.about.waypoints.body": (
            "Waypointak mapan eta munduan argi-izpi gisa agertzen dira, heriotza-puntu "
            "automatikoekin eta Nether/Overworld arteko 1:8 bihurketarekin. Jokalari bakarrak "
            "azpimundu bakarra darabil; zerbitzariek azpimundu automatiko batekin hasten dira, "
            "urrutira teleportatzean banatzen dena. Ctrl+klik Azpimunduan waypoint globalak kudeatzen ditu."
        ),
        "minimap.about.fairplay": "Joko garbia eta zerbitzariaren arauak",
        "minimap.about.fairplay.body": (
            "Zerbitzariek eginbideak mugatu ditzakete txateko Xaero fair-play kodeekin: "
            "fair-play-ek erradarra eta leizeak desaktibatzen ditu Netherretik kanpo, eta "
            "no-minimap-ek minimapa guztiz ezkutatzen du. Modu seguruak muga berak aplikatzen "
            "ditu zure kabuz."
        ),
        "minimap.about.port": "Egokitzapen honi buruz",
        "minimap.about.port.body": (
            "Eaglercraft 1.8.8rako (TeaVM eta mahaigaineko LWJGL) Java egokitzapen natiboa, "
            "Minecraft 1.8.8ko Xaero's Minimap-en oinarritua. Ez dago thexaerorekin lotuta. "
            "Modaren zenbait integrazio (World Map, teleportazio pluginak, jarraitutako "
            "jokalariak) ez daude erabilgarri; teleportazioak txat-komandoak erabiltzen ditu."
        ),
        "minimap.about.footer": "Jatorrizko moda: thexaero. Jatorrizko itzulpenak CC0 1.0 lizentziapean.",
        "minimap.about.openLink": "CurseForge orria",
        "minimap.about.openLink.tooltip": "Ireki Xaero's Minimap-en jatorrizko orria CurseForge-n",
        "minimap.gui.about": "Honi buruz",
        "minimap.gui.settingsTitle": "Xaero's Minimap ezarpenak",
        "minimap.gui.optionsButton": "Minimapa...",
        "minimap.gui.videoSettingsEntry": "Minimapa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Dimentsio ezezaguna",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Agertokia",
    },
    "mt_MT": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Dwar Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap minn thexaero, iġġarrat b'mod nattiv għal Eaglercraft 1.8.8. "
            "Taħdem direttament fil-klijent mingħajr mod ta' Forge jew fajls ta' mappa esterni."
        ),
        "minimap.about.features": "Mappa u Radar",
        "minimap.about.features.body": (
            "Minimappa kwadra jew ċirkolari li ddur b'fond tal-art u inklinazzjonijiet, kuluri "
            "tal-bijomi, mapep awtomatiċi tal-għerien, gradilja ta' chunks, chunks ta' slime, "
            "saff ta' dawl u radar ta' entitajiet konfigurabbli. It-madum jinżamm fil-memorja "
            "u b'għażla fis-sistema virtwali tal-fajls tal-browser."
        ),
        "minimap.about.keys": "Ċwievet Awtomatiċi",
        "minimap.about.keys.body": (
            "Y jiftaħ dawn l-issettjar. Żomm Z biex tkabbar il-minimappa. I u O jagħmlu zoom. "
            "B joħloq waypoint, Numpad + minnufih (tiżloq għal waħda temporanja) u U jiftaħ "
            "il-lista. Iċ-ċwievet kollha jistgħu jinbidlu fil-Kontrolli."
        ),
        "minimap.about.waypoints": "Waypoints u Sub-Dinjiet",
        "minimap.about.waypoints.body": (
            "Il-waypoints jidher fuq il-mappa u bħala raggi ta' dawl fid-dinja, b'punti "
            "awtomatiċi tal-mewt u konverżjoni 1:8 bejn Nether u Overworld. Logħob ta' "
            "plejer wieħed juża sub-dinja waħda; is-servers jibdew f'waħda awtomatika li "
            "tinqasam wara teleportazzjoni 'il bogħod. Ctrl+klikk fuq Sub-Dinja timmaniġġja dawk globali."
        ),
        "minimap.about.fairplay": "Fair-Play u Regoli tas-Server",
        "minimap.about.fairplay.body": (
            "Is-servers jistgħu jillimitaw karatteristiċi b'kodiċijiet fair-play ta' Xaero "
            "fiċ-chat: fair-play jiskonnettja r-radar u l-għerien barra n-Nether, u no-minimap "
            "jaħbi l-minimappa għal kollox. Il-Modalità Sikura tapplika l-istess limiti ruħek."
        ),
        "minimap.about.port": "Dwar Din il-Verżjoni",
        "minimap.about.port.body": (
            "Verżjoni nattiva Java għal Eaglercraft 1.8.8 (TeaVM u LWJGL tad-desktop), "
            "ispirata minn Xaero's Minimap għal Minecraft 1.8.8. Mhix affiljata ma' thexaero. "
            "Xi integrazzjonijiet tal-mod (World Map, plugins tat-teleportazzjoni, plejers "
            "segwiti) mhumiex disponibbli; it-teleportazzjoni tuża kmandi taċ-chat."
        ),
        "minimap.about.footer": "Mod oriġinali minn thexaero. Traduzzjonijiet oriġinali taħt CC0 1.0.",
        "minimap.about.openLink": "Paġna CurseForge",
        "minimap.about.openLink.tooltip": "Iftaħ il-paġna oriġinali ta' Xaero's Minimap fuq CurseForge",
        "minimap.gui.about": "Dwar",
        "minimap.gui.settingsTitle": "Settings ta' Xaero's Minimap",
        "minimap.gui.optionsButton": "Minimappa...",
        "minimap.gui.videoSettingsEntry": "Minimappa...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "L-End",
        "minimap.gui.dimension.unknown": "Dimensjoni Mhux Magħrufa",
        "minimap.gui.subworld.auto": "Awtomatiku",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "mi_NZ": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Mō Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap nā thexaero, kua whakawhitia mārika ki Eaglercraft 1.8.8. "
            "Ka rere tonu i roto i te kiritaki, kāore he mod Forge, kāore hoki he kōnae mapi waho."
        ),
        "minimap.about.features": "Mapi me te Irirangi",
        "minimap.about.features.body": (
            "Mapi iti tapawhā, porohita huri rānei me te hōhonutanga o te whenua me ngā rōnaki, "
            "ngā tae koiora, ngā mapi ana aunoa, te mātiti chunk, ngā chunk slime, te apotoro "
            "mārama me te irirangi iho ka taea te whakarite. Ka penapena ngā tairā ki te "
            "pūmahara me te kōnae mariko o te tirotiro ina hiahiatia."
        ),
        "minimap.about.keys": "Ngā Patene Taunoa",
        "minimap.about.keys.body": (
            "Ka whakatuwhera a Y i ēnei tautuhinga. Puritia a Z hei whakanui i te mapi. Ko I "
            "rāua ko O hei whakatata, whakamamao. Ka hanga a B i te puwāhi ara, Numpad + ināianei "
            "tonu (tītiko mō tētahi taupua), ā, ka whakatuwhera a U i te rārangi. Ka taea katoa "
            "te huri i raro i ngā Mana Whakahaere."
        ),
        "minimap.about.waypoints": "Ngā Puwāhi Ara me ngā Ao-iti",
        "minimap.about.waypoints.body": (
            "Ka puta ngā puwāhi ara ki runga i te mapi me te āhua he kurama mārama i te ao, me "
            "ngā puwāhi matenga aunoa me te whakawhiti 1:8 i waenga i Nether me Overworld. "
            "Kotahi te ao-iti mō te takitahi; ka tīmata ngā tūmau ki te aunoa ka wehe ina "
            "nekeneke tawhiti. Ctrl+patopato i te Ao-iti hei whakahaere i ngā puwāhi ao."
        ),
        "minimap.about.fairplay": "Tākaro Tika me ngā Ture Tūmau",
        "minimap.about.fairplay.body": (
            "Ka taea e ngā tūmau te whakaiti āhuatanga mā ngā waehere fair-play Xaero i roto i "
            "te kōrerorero: ka weto te fair-play i te irirangi me ngā ana i waho o Nether, ā, "
            "ka huna te no-minimap i te mapi katoa. Ka hoatu te Aratau Haumaru i aua tepenga "
            "anō ki a koe."
        ),
        "minimap.about.port": "Mō Tēnei Whakawhitihanga",
        "minimap.about.port.body": (
            "He whakawhitihanga Java mārika mō Eaglercraft 1.8.8 (TeaVM me LWJGL papamahi), i "
            "whakaohoohotia e Xaero's Minimap mō Minecraft 1.8.8. Kāore i te hono ki a thexaero. "
            "Kāore ētahi hononga motuhake (World Map, mono nekeneke tūmau, kaitākaro whai) e "
            "wātea ana; ka whakamahi te nekeneke i ngā whakahau kōrerorero."
        ),
        "minimap.about.footer": "Te mod taketake nā thexaero. Ngā whakamāoritanga taketake i raro i CC0 1.0.",
        "minimap.about.openLink": "Whārangi CurseForge",
        "minimap.about.openLink.tooltip": "Whakatuwhera i te whārangi taketake o Xaero's Minimap ki CurseForge",
        "minimap.gui.about": "Mō",
        "minimap.gui.settingsTitle": "Tautuhinga Xaero's Minimap",
        "minimap.gui.optionsButton": "Mapi iti...",
        "minimap.gui.videoSettingsEntry": "Mapi iti...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Te End",
        "minimap.gui.dimension.unknown": "Āhuatanga Tē Mōhiotia",
        "minimap.gui.subworld.auto": "Aunoa",
        "minimap.gui.subworld.spawn": "Puwāhi Tīmatanga",
    },
    "se_NO": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap birra",
        "minimap.about.intro": (
            "Thexaero Xaero's Minimap, natiivvalaččat sirrejuvvon Eaglercraft 1.8.8 várás. "
            "Dat doaibmá njuolgga klienttas Forge-modda dahje olgguldas kárta-fiilla haga."
        ),
        "minimap.about.features": "Kárta ja radar",
        "minimap.about.features.body": (
            "Kvadráhta dahje jorggaleaddji biires minikárta eatnandievdodagain ja čázáhusaiguin, "
            "bioma-ivdniiguin, automáhtalaš goaikártaiguin, chunk-fierrui, slime-chunkkaiguin, "
            "čuovgga-dildui ja heivehttojuvvon entitehta-radarii. Kárta-bihtát vurkejuvvojit "
            "muitui ja hálidame neahttalogahaga virtuála fiilla-vuogádahkii."
        ),
        "minimap.about.keys": "Dohkkehahtti boallobealddit",
        "minimap.about.keys.body": (
            "Y rahppá dáid heivehusaid. Doala Z minikárta stuoridit várás. I ja O sullájehallet. "
            "B ráhkada geaidnopuđđu, Numpad + daguhallet (njávgádallan temporary), ja U rahppá "
            "listtu. Buot boallobealddit sáhttet nuppáštuvvot Stivrema vuolábealde."
        ),
        "minimap.about.waypoints": "Geaidnopuđát ja vuollemáilbmit",
        "minimap.about.waypoints.body": (
            "Geaidnopuđát oidnojit kártas ja čuovggasuodjalan máilmmis, automáhtalaš jápmima-"
            "puđđáiguin ja 1:8-molsupmáin Nether ja Overworld gaskkas. Ovttageardáspealus lea "
            "okta vuollemáilbmi; serverrat álget automáhtalaččat mii juhkkojuvvo guhkes "
            "teleporta maŋŋel. Ctrl+deaddil Vuollemáilmmi globála geaidnopuđđáid várás."
        ),
        "minimap.about.fairplay": "Fair-play ja server-njuolggadusat",
        "minimap.about.fairplay.body": (
            "Serverrat sáhttet ráddjet doaimmaid Xaero fair-play-kodaiguin čáhttas: fair-play "
            "bisáneha radara ja gohččumat olggobealde Nether, ja no-minimap čieha minikárta "
            "olles. Sihkarlaš vuohki geavaha seamma ráddjehusaid ieš-beroštumi mielde."
        ),
        "minimap.about.port": "Dán portta birra",
        "minimap.about.port.body": (
            "Natiiva Java-portta Eaglercraft 1.8.8 várás (TeaVM ja LWJGL dihtorii), inspirairejuvvon "
            "Minecraft 1.8.8 Xaero's Minimapas. Ii gulle thexaerui. Muhtun mod-ovttastuvvamat "
            "(World Map, teleport-lasiheapmit, čuovvujuvvon speallut) eai leat; teleporta "
            "geavaha čáhta-gohččumiid."
        ),
        "minimap.about.footer": "Almmolaš modda: thexaero. Almmolaš jorgalusat CC0 1.0 vuolábealde.",
        "minimap.about.openLink": "CurseForge siidu",
        "minimap.about.openLink.tooltip": "Rahpat Xaero's Minimap almmolaš siiddu CurseForges",
        "minimap.gui.about": "Birra",
        "minimap.gui.settingsTitle": "Xaero's Minimap heivehusat",
        "minimap.gui.optionsButton": "Minikárta...",
        "minimap.gui.videoSettingsEntry": "Minikárta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Dovdameahttun dimenšuvdna",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "la_LA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "De Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap a thexaero facta, native in Eaglercraft 1.8.8 translata. "
            "Intra clientem currit, sine modificatione Forge aut tabula externa."
        ),
        "minimap.about.features": "Tabula et Radar",
        "minimap.about.features.body": (
            "Tabula parva quadrata aut orbiculata volubilis cum altitudine terrae et clivis, "
            "coloribus biomatum, tabulis speluncarum automaticis, rete frustorum, frustis "
            "limorum, strato lucis et radari entitatum configurabili. Tessellae in memoria "
            "et pro arbitrio in systemate limarium virtuali navigatri servantur."
        ),
        "minimap.about.keys": "Claves Defectae",
        "minimap.about.keys.body": (
            "Y has optiones aperit. Z pressum tabulam auget. I et O propius longiusque "
            "spectant. B punctum viae creat, Numpad + statim (cubans temporarium) et U "
            "indicem aperit. Omnes claves in Gubernationibus mutari possunt."
        ),
        "minimap.about.waypoints": "Puncta Viae et Submundi",
        "minimap.about.waypoints.body": (
            "Puncta in tabula et ut radii lucis in mundo apparent, cum punctis mortis "
            "automaticis et conversione 1:8 inter Nether et Overworld. Ludus unius lusoris uno "
            "submundo utitur; servitores submundo automatico incipiunt qui post longum "
            "teleportum dividitur. Ctrl+click in Submundum puncta universalia administrat."
        ),
        "minimap.about.fairplay": "Aequitas Ludusque Servitoris",
        "minimap.about.fairplay.body": (
            "Servitores facultates codicibus fair-play Xaero in colloquio coercere possunt: "
            "fair-play radarem et speluncas extra Nether arcet, no-minimap autem totam tabulam "
            "celat. Modus Tutus eosdem limites tibi ipsi imponit."
        ),
        "minimap.about.port": "De Hac Translatione",
        "minimap.about.port.body": (
            "Translatio nativa Java pro Eaglercraft 1.8.8 (TeaVM et LWJGL computatri), "
            "inspirata a Xaero's Minimap pro Minecraft 1.8.8. Non cum thexaero sociata. "
            "Quaedam integrationes (World Map, additamenta teleporti, lusores vestigati) "
            "desunt; teleportus praeceptis colloquii utitur."
        ),
        "minimap.about.footer": "Modificatio originalis a thexaero. Interpretationes originales sub CC0 1.0.",
        "minimap.about.openLink": "Pagina CurseForge",
        "minimap.about.openLink.tooltip": "Paginam originalem Xaero's Minimap in CurseForge aperire",
        "minimap.gui.about": "De",
        "minimap.gui.settingsTitle": "Optiones Xaero's Minimap",
        "minimap.gui.optionsButton": "Tabula parva...",
        "minimap.gui.videoSettingsEntry": "Tabula parva...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Finis",
        "minimap.gui.dimension.unknown": "Dimensio Incognita",
        "minimap.gui.subworld.auto": "Auto",
        "minimap.gui.subworld.spawn": "Ortus",
    },
    "eo_UY": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Pri Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap de thexaero, denaske portita al Eaglercraft 1.8.8. "
            "Ĝi funkcias rekte ene de la kliento sen Forge-modifo aŭ ekstera mapdosiero."
        ),
        "minimap.about.features": "Mapo kaj Radaro",
        "minimap.about.features.body": (
            "Kvadrata aŭ turniĝanta ronda etmapo kun terena profundo kaj deklivoj, biomkoloroj, "
            "aŭtomataj kavernmapoj, erokrado (chunks), ŝlimaeroj, lumtavolo kaj agordebla "
            "entradaro. Mapteroĉoj konserviĝas en memoro kaj laŭvole en la virtuala "
            "dosiersistemo de la retumilo."
        ),
        "minimap.about.keys": "Defaŭltaj Klavoj",
        "minimap.about.keys.body": (
            "Y malfermas ĉi tiujn agordojn. Tenu Z por pligrandigi la etmapon. I kaj O zomas. "
            "B kreas vojpunkton, Numpad + tuj (kaŭrante por provizora) kaj U malfermas la "
            "liston. Ĉiuj klavoj ŝanĝeblas en Stiradoj → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Vojpunktoj kaj Submondoj",
        "minimap.about.waypoints.body": (
            "Vojpunktoj aperas sur la mapo kaj kiel lumradioj en la mondo, kun aŭtomataj "
            "mortpunktoj kaj 1:8 konvertiĝo inter Nether kaj Overworld. Unu ludanto uzas unun "
            "submondon; serviloj komenciĝas en aŭtomata submondo kiu dividiĝas post fora "
            "teleportiĝo. Ctrl+klako sur Submondo administras ĝeneralajn vojpunktojn."
        ),
        "minimap.about.fairplay": "Justa Ludo kaj Servilaj Reguloj",
        "minimap.about.fairplay.body": (
            "Serviloj povas limigi funkciojn per normaj Xaero fair-play-kodoj en la babilejo: "
            "fair-play malŝaltas radaron kaj kavernojn ekster Nether, kaj no-minimap tute "
            "kasas la etmapon. Sekura Reĝimo mem aplikas la samajn limojn al vi."
        ),
        "minimap.about.port": "Pri Ĉi Tiu Portigo",
        "minimap.about.port.body": (
            "Denaska Java-portigo por Eaglercraft 1.8.8 (TeaVM kaj labortabla LWJGL), "
            "inspirita de Xaero's Minimap por Minecraft 1.8.8. Ne ligita al thexaero. Iuj "
            "modifspecifaj integriĝoj (World Map, teleportaj kromprogramoj, sekvataj "
            "ludantoj) mankas; teleportiĝo uzas babilejajn komandojn."
        ),
        "minimap.about.footer": "Originala modifo de thexaero. Originalaj tradukoj sub CC0 1.0.",
        "minimap.about.openLink": "Paĝo CurseForge",
        "minimap.about.openLink.tooltip": "Malfermi la originalan paĝon de Xaero's Minimap ĉe CurseForge",
        "minimap.gui.about": "Pri",
        "minimap.gui.settingsTitle": "Agordoj de Xaero's Minimap",
        "minimap.gui.optionsButton": "Etmapo...",
        "minimap.gui.videoSettingsEntry": "Etmapo...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "La End",
        "minimap.gui.dimension.unknown": "Nekonata Dimensio",
        "minimap.gui.subworld.auto": "Aŭtomata",
        "minimap.gui.subworld.spawn": "Aperpunkto",
    },
    "gv_IM": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Mychione Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap liorish thexaero, er ny choyrt dys Eaglercraft 1.8.8 dy dooghyssagh. "
            "T'eh roie sthie 'sy client fegooish mod Forge ny coadan caslys-seihll cheumooie."
        ),
        "minimap.about.features": "Caslys & Radar",
        "minimap.about.features.body": (
            "Myn-chaslys kerrinagh ny kiarkylagh chyndaaagh lesh diunid y thallooin as cliaughyn, "
            "daaghyn biome, caslyssyn ooig seyr-obbragh, grid chunk, chunkyn slime, cooyrt "
            "sollys as radar cretooryn foddee yn ymmydeyr cummey. Ta ny veeallaghyn freilt ayns "
            "cooinaghtyn as my sailliu ayns corys coadanyn far-bioal y voyr-akin."
        ),
        "minimap.about.keys": "Ogheryn Bunneydagh",
        "minimap.about.keys.body": (
            "Ta Y fosley ny soiaghyn shoh. Cumm Z dys y myn-chaslys y vooadaghey. Ta I as O "
            "gleashaghey magh as sthie. Ta B jannoo boayl cowrey, Numpad + er-y-traa (bieauaghey "
            "son cummal ghiare) as U fosley y rolley. Foddee dagh ogher ve caghlaaít ayns Kiarail."
        ),
        "minimap.about.waypoints": "Boaylyn Cowrey & Fo-Seihll",
        "minimap.about.waypoints.body": (
            "Ta boaylyn cowrey ry-akin er y chaslys as myr garraneyn sollys 'sy seihll, lesh "
            "boaylyn baase seyr-obbragh as caghlaa 1:8 eddyr Nether as Overworld. Ta un "
            "cloieder jannoo ymmyd jeh un fo-seihll; ta fir-vrittaneeyn goaill toshiaght ayns "
            "fer seyr-obbragh ta rheynn lurg teleport foddey. Ctrl+click er Fo-Seihll son boaylyn seihll."
        ),
        "minimap.about.fairplay": "Cluichaght Chairagh & Reillyn Freilt",
        "minimap.about.fairplay.body": (
            "Foddee freiltee lhiettal troghidyn lesh coadanyn fair-play Xaero 'sy chat: ta "
            "fair-play dooghey radar as ooigyn mooie Nether, as ta no-minimap follaghey yn "
            "caslys ooilley cooidjagh. Ta Moad Sauchey cur ny caghlaaghyn cheddin ort hene."
        ),
        "minimap.about.port": "Mychione y Choyrt Shoh",
        "minimap.about.port.body": (
            "Caghlaa Java dooghyssagh son Eaglercraft 1.8.8 (TeaVM as LWJGL deskeep), er ny "
            "ghreinney liorish Xaero's Minimap son Minecraft 1.8.8. Cha nel kianglt rish "
            "thexaero. Cha nel paart jeh kianglaghyn y vod (World Map, pluginyn teleport, "
            "cloiederyn er nyn eiyrt) ayn; ta teleport jannoo ymmyd jeh sarey chat."
        ),
        "minimap.about.footer": "Mod bunneydagh liorish thexaero. Çhyndaaghyn bunneydagh fo CC0 1.0.",
        "minimap.about.openLink": "Duillag CurseForge",
        "minimap.about.openLink.tooltip": "Fosley duillag bunneydagh Xaero's Minimap er CurseForge",
        "minimap.gui.about": "Mychione",
        "minimap.gui.settingsTitle": "Soiaghyn Xaero's Minimap",
        "minimap.gui.optionsButton": "Myn-chaslys...",
        "minimap.gui.videoSettingsEntry": "Myn-chaslys...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "Yn End",
        "minimap.gui.dimension.unknown": "Mooadys Gyn Fys",
        "minimap.gui.subworld.auto": "Seyr-obbragh",
        "minimap.gui.subworld.spawn": "Spawn",
    },
    "kw_GB": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "A-dro dhe Xaero's Minimap",
        "minimap.about.intro": (
            "Xaero's Minimap gans thexaero, porthys yn naturel dhe Eaglercraft 1.8.8. "
            "Yma ow resek y'n klyyent heb mod Forge na restren map a-ves."
        ),
        "minimap.about.features": "Map ha Radar",
        "minimap.about.features.body": (
            "Byhanmap pedrek po kylghyl troyllys gans downter an nor ha lederow, liwyow biom, "
            "mappys mogow awtomatek, gweyth chunk, chunks slime, gwisk golow ha radar "
            "entyttys formadow. Gwirhweytha yw teylennow y'n kov ha yn system restrennow "
            "ferwel an pelegel mar mynnydh."
        ),
        "minimap.about.keys": "Allwhedhow Defowt",
        "minimap.about.keys.body": (
            "Y a eger an settyansow ma. Syns Z dhe vrasa an byhanmap. I ha O a zoum. B a wruth "
            "poynt fordh, Numpad + war an dro (skwatya rag poynt dempor) hag U a eger an "
            "rol. Res yw chanjya pub allwhedh yn Governansow."
        ),
        "minimap.about.waypoints": "Poyntys Fordh hag Isbysi",
        "minimap.about.waypoints.body": (
            "Yma poyntys fordh ow tiskwedhes war an map ha kepar ha gwaynyow golow y'n bys, gans "
            "poyntys mernans awtomatek ha treylyans 1:8 yntre Nether hag Overworld. Onan "
            "gwariour a us udn isbys; servjyoryon a dhalleth yn awtomatek hag a rann wosa "
            "teleport pell. Ctrl+klek war Isbys rag poyntys ollvysel."
        ),
        "minimap.about.fairplay": "Gwari Gweyth ha Reolyow Servjyer",
        "minimap.about.fairplay.body": (
            "Servjyoryon a yll finwelhegi gnasow gans kodhow fair-play Xaero y'n kesklappa: "
            "fair-play a dhibarth radar ha mogow a-ves dhe Nether, ha no-minimap a gudh an "
            "byhanmap oll. Modh Saws a wor an keth finwethow dhis dha honan."
        ),
        "minimap.about.port": "A-dro dhe'n Porth Ma",
        "minimap.about.port.body": (
            "Porth Java naturel rag Eaglercraft 1.8.8 (TeaVM ha LWJGL desek), awenys gans "
            "Xaero's Minimap rag Minecraft 1.8.8. Heb kevreans dhe thexaero. Nebes "
            "keskeworansow an mod (World Map, pluginyow teleport, gwarioryon helerghys) nag "
            "usons ow kavoes; teleport a us komondys kesklappa."
        ),
        "minimap.about.footer": "Mod gwreydhek gans thexaero. Treylyansow gwreydhek yn-dann CC0 1.0.",
        "minimap.about.openLink": "Folen CurseForge",
        "minimap.about.openLink.tooltip": "Egeri folen gwreydhek Xaero's Minimap war CurseForge",
        "minimap.gui.about": "A-dro dhe",
        "minimap.gui.settingsTitle": "Settyansow Xaero's Minimap",
        "minimap.gui.optionsButton": "Byhanmap...",
        "minimap.gui.videoSettingsEntry": "Byhanmap...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "An End",
        "minimap.gui.dimension.unknown": "Myns Anaswothys",
        "minimap.gui.subworld.auto": "Awtomatek",
        "minimap.gui.subworld.spawn": "Dallethva",
    },
    "qya_AA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimapo nümen",
        "minimap.about.intro": (
            "Xaero's Minimap, thexaero carnes, natívë hullina Eaglercraft 1.8.8-nna. "
            "Síla tanca-óressë lá Forge-lámanna hya etelinya cemen-lanta."
        ),
        "minimap.about.features": "Cemen-lanta ar Úrë-cemi",
        "minimap.about.features.body": (
            "Tilina hya hlára pelya nelya-cemen-lanta, ambaro nuquerna ar sampar, lassi-"
            "carner, autó-morion-lanta, chunk-sinta, slime-chunk, calma-telumë ar "
            "mátima ëaron úrë-cemi. I lantor nainiëva míriessë ar kámessë i browzero "
            "hwanwë tancolo ménielmë."
        ),
        "minimap.about.keys": "Estë Lámennar",
        "minimap.about.keys.body": (
            "Y latyë sina samnar. Harya Z pa taniquelë. I ar O tanuvë. B carnë lenda-nórë, "
            "Numpad + ríma (hlópala lúmëa) ar U latyë quetion. Ilyë lámennar mátuva mí "
            "Turin → Xaero's Minimap."
        ),
        "minimap.about.waypoints": "Lenda-nórër ar Nu-ambaror",
        "minimap.about.waypoints.body": (
            "I lenda-nórër cennar i lantassë ar ve calma-tyellar i ambaressë, autó-qualmë-nórër "
            "ar 1:8 tulca i Nether/Overworld endë. Er-olórië sante er nu-ambaro; i "
            "sárëor tulë autó nu-ambaressë ya palkana andë ménielmello. Ctrl+click "
            "Nu-ambaressë turië ilyë-lenda-nórër."
        ),
        "minimap.about.fairplay": "Melma Télaro ar Sárëo Sanwi",
        "minimap.about.fairplay.body": (
            "Sárëor pole limpë samnar Xaero fair-play lámennoin i quetessë: fair-play "
            "untúpa i úrë-cemi ar morion-lanta et Nether, ar no-minimap nurta i lanta "
            "ilyan. Harya-mátie sante sina nairë lenyessë."
        ),
        "minimap.about.port": "Sina Hulmëo Nümen",
        "minimap.about.port.body": (
            "Natívë Java hulmë Eaglercraft 1.8.8-nna (TeaVM ar LWJGL), hlarina Minecraft "
            "1.8.8 Xaero's Minimapallo. Lá vanima thexaero-nna. Nairë ménielmë-lámar "
            "(World Map, sárë ménielmë-lámennar, tiriëva olóriër) umir sís; ménielmë "
            "sante quetessë tecin."
        ),
        "minimap.about.footer": "Nésima lámanna: thexaero. Nésima parma-tiryar CC0 1.0 nu.",
        "minimap.about.openLink": "CurseForge Hyarmen",
        "minimap.about.openLink.tooltip": "Latyë i nésima Xaero's Minimap hyarmen CurseForgessë",
        "minimap.gui.about": "Nümen",
        "minimap.gui.settingsTitle": "Xaero's Minimap Samnar",
        "minimap.gui.optionsButton": "Cemen-lanta...",
        "minimap.gui.videoSettingsEntry": "Cemen-lanta...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "I End",
        "minimap.gui.dimension.unknown": "Úquétima Vilya",
        "minimap.gui.subworld.auto": "Autó",
        "minimap.gui.subworld.spawn": "Tulca",
    },
    "tlh_AA": {
        "key.categories.xaerominimap": "Xaero's Minimap",
        "minimap.about.title": "Xaero's Minimap qech",
        "minimap.about.intro": (
            "thexaero chenmoH Xaero's Minimap; Eaglercraft 1.8.8vaD natIv ngeHpu'. "
            "client Sorghbe'chugh, Forge mod pagh De' nov poQbe'."
        ),
        "minimap.about.features": "pu'jIn RADAR je",
        "minimap.about.features.body": (
            "tInpu'bogh pagh jojmo' cheghpu'bogh mach pu'jIn: yor Hat, bIQtIq nguv, "
            "net-tu' ghor De', chunk tlhal, slime chunks, wov ghogh je nguvlaHbogh "
            "HaSta RADAR. De' wIch poltaH, DaneHchugh SeHlaw poltaH."
        ),
        "minimap.about.keys": "HablI' SeHlaw",
        "minimap.about.keys.body": (
            "Y ngaS Qap SeHlaw. Z jonSa'pu' tInmoH. I O je 'el 'ej chel. B DaH chenmoH "
            "leng 'och, Numpad + DoH chenmoH (torghchugh poHHom), U tetlh ngaS. "
            "Hoch HablI' choHlaH SeHlaw."
        ),
        "minimap.about.waypoints": "leng 'ochmey mach qo'mey je",
        "minimap.about.waypoints.body": (
            "leng 'ochmey leghpu' pu'jInDaj 'ej qo' wov Sorgh, net-Hegh 'ochmey 'ej 1:8 "
            "Nether/Overworld tlhegh. wa' QujwI' wa' mach qo' lo'; patmey net chenmoH "
            "Daghovchugh Hop jolpat muv. Ctrl+click mach qo' Hoch 'ochmey SeH."
        ),
        "minimap.about.fairplay": "lujbe' Quj pat chut je",
        "minimap.about.fairplay.body": (
            "patmey jor Xaero fair-play ngInmey QInDaj lo'taHvIS: fair-play chIch "
            "RADAR ghor De' je QImbe' Nether Hur; no-minimap Hoch pu'jIn So'. "
            "QanQor mIw' rap choH chaw'be' SoH."
        ),
        "minimap.about.port": "ngeHvam qech",
        "minimap.about.port.body": (
            "Eaglercraft 1.8.8 (TeaVM LWJGL je)vaD Java ngeH natIv, Minecraft 1.8.8 "
            "Xaero's Minimap mungDaj. thexaero muvbe'. latlh mod muvchuq (World Map, "
            "pat jolpat, QujwI' tojwI') tu'lu'be'; jolpat QIn ra'wI' lo'."
        ),
        "minimap.about.footer": "wa'DIch mod: thexaero. wa'DIch mu'mey CC0 1.0 ghItlh.",
        "minimap.about.openLink": "CurseForge 'uD",
        "minimap.about.openLink.tooltip": "CurseForgeDaq wa'DIch Xaero's Minimap 'uD poSmoH",
        "minimap.gui.about": "qech",
        "minimap.gui.settingsTitle": "Xaero's Minimap SeHlaw",
        "minimap.gui.optionsButton": "mach pu'jIn...",
        "minimap.gui.videoSettingsEntry": "mach pu'jIn...",
        "minimap.gui.dimension.overworld": "Overworld",
        "minimap.gui.dimension.nether": "Nether",
        "minimap.gui.dimension.end": "End",
        "minimap.gui.dimension.unknown": "Sovbe'bogh qo'",
        "minimap.gui.subworld.auto": "net",
        "minimap.gui.subworld.spawn": "mung",
    },
})

ABOUT_I18N["val_ES"] = _variant(
    "ca_ES",
    minimap__about__features__body=(
        "Minimapa quadrat o circular giratori amb profunditat del terreny i pendents, "
        "colors de bioma, mapes de coves automàtics, graella de chunks, chunks de llims, "
        "capa de llum i radar d'entitats configurable. Les tessel·les es guarden en la "
        "memòria cau i, opcionalment, al sistema de fitxers virtual del navegador."
    ),
    minimap__about__keys__body=(
        "Y obri esta configuració. Mantén Z per ampliar el minimapa. I i O fan zoom. "
        "B crea un waypoint, + del teclat numèric en crea un a l'instant (ajupit per a un "
        "de temporal) i U obri la llista. Totes les tecles es poden canviar a Controls."
    ),
)
