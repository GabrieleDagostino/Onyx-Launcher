package it.minimal.tvlauncher.data;

import android.content.Context;

import java.util.Locale;

/**
 * Lightweight, zero-overhead i18n engine supporting IT, EN, FR, ES.
 * Auto-detects the TV's system language; falls back to English (en) if unsupported.
 */
public final class I18n {
    public static final String IT = "it";
    public static final String EN = "en";
    public static final String FR = "fr";
    public static final String ES = "es";

    public static final String[] SUPPORTED = {IT, EN, FR, ES};

    private I18n() {}

    public static String getLang(Context c) {
        String saved = LauncherPrefs.getLanguage(c);
        if (isSupported(saved)) return saved;
        String sys = Locale.getDefault().getLanguage();
        if (sys != null) {
            sys = sys.toLowerCase(Locale.ROOT);
            if (isSupported(sys)) return sys;
        }
        return EN;
    }

    public static boolean isSupported(String code) {
        return IT.equals(code) || EN.equals(code) || FR.equals(code) || ES.equals(code);
    }

    public static String nextLang(String current) {
        for (int i = 0; i < SUPPORTED.length; i++) {
            if (SUPPORTED[i].equals(current)) {
                return SUPPORTED[(i + 1) % SUPPORTED.length];
            }
        }
        return EN;
    }

    public static Locale locale(Context c) {
        String l = getLang(c);
        if (IT.equals(l)) return Locale.ITALIAN;
        if (FR.equals(l)) return Locale.FRENCH;
        if (ES.equals(l)) return new Locale("es", "ES");
        return Locale.ENGLISH;
    }

    public static String langDisplayName(String code) {
        if (IT.equals(code)) return "Italiano";
        if (FR.equals(code)) return "Français";
        if (ES.equals(code)) return "Español";
        return "English";
    }

    public static String langShortCode(String code) {
        if (IT.equals(code)) return "IT";
        if (FR.equals(code)) return "FR";
        if (ES.equals(code)) return "ES";
        return "EN";
    }

    private static String pick(Context c, String it, String en, String fr, String es) {
        String l = getLang(c);
        if (IT.equals(l)) return it;
        if (FR.equals(l)) return fr;
        if (ES.equals(l)) return es;
        return en;
    }

    // ---- Greeting & Header ----
    public static String greetingMorning(Context c) {
        return pick(c, "Buongiorno", "Good morning", "Bonjour", "Buenos días");
    }
    public static String greetingAfternoon(Context c) {
        return pick(c, "Buon pomeriggio", "Good afternoon", "Bon après-midi", "Buenas tardes");
    }
    public static String greetingEvening(Context c) {
        return pick(c, "Buonasera", "Good evening", "Bonsoir", "Buenas noches");
    }
    public static String ctxFavorites(Context c) {
        return pick(c, "Preferiti", "Favorites", "Favoris", "Favoritos");
    }
    public static String ctxReordering(Context c) {
        return pick(c, "Riordino", "Reordering", "Réorganisation", "Reordenando");
    }
    public static String ctxQuickActions(Context c) {
        return pick(c, "Azioni rapide", "Quick Actions", "Actions rapides", "Acciones rápidas");
    }
    public static String ctxSystem(Context c) {
        return pick(c, "Sistema", "System", "Système", "Sistema");
    }

    // ---- Hero & Move Mode ----
    public static String moveBadge(Context c) {
        return pick(c, "RIORDINO", "MOVE MODE", "DÉPLACER", "MOVER");
    }
    public static String moveHint(Context c) {
        return pick(c,
                "Usa ← → per spostare · OK per salvare · Indietro per annullare",
                "Use ← → to move · OK to save · Back to cancel",
                "Utilisez ← → pour déplacer · OK pour enregistrer · Retour pour annuler",
                "Usa ← → para mover · OK para guardar · Atrás para cancelar");
    }
    public static String favoritesEmpty(Context c) {
        return pick(c, "Preferiti vuoti", "Favorites empty", "Favoris vides", "Favoritos vacíos");
    }
    public static String favoritesEmptyHint(Context c) {
        return pick(c,
                "Apri Tutte le app per aggiungere le tue app",
                "Open All Apps to pin apps to Home",
                "Ouvrez Toutes les apps pour épingler vos apps",
                "Abre Todas las apps para fijar apps en Inicio");
    }

    // ---- Utility Shelf & Footer ----
    public static String sectionSystemLibrary(Context c) {
        return pick(c, "SISTEMA & LIBRERIA", "SYSTEM & LIBRARY", "SYSTÈME & BIBLIOTHÈQUE", "SISTEMA Y BIBLIOTECA");
    }
    public static String utilAllApps(Context c) {
        return pick(c, "Tutte le app", "All Apps", "Toutes les apps", "Todas las apps");
    }
    public static String utilInputs(Context c) {
        return pick(c, "Ingressi / HDMI", "Inputs / HDMI", "Entrées / HDMI", "Entradas / HDMI");
    }
    public static String utilSettings(Context c) {
        return pick(c, "Impostazioni", "Settings", "Paramètres", "Ajustes");
    }
    public static String utilAppInfo(Context c) {
        return pick(c, "Info app", "App Info", "Infos app", "Info de app");
    }
    public static String hintArrows(Context c) { return pick(c, "Frecce", "Arrows", "Flèches", "Flechas"); }
    public static String hintNavigate(Context c) { return pick(c, "Naviga", "Navigate", "Naviguer", "Navegar"); }
    public static String hintOpen(Context c) { return pick(c, "Apri", "Open", "Ouvrir", "Abrir"); }
    public static String hintHoldMenu(Context c) {
        return pick(c, "Hold OK / M", "Hold OK / M", "Maint. OK / M", "Mantén OK / M");
    }
    public static String hintOptions(Context c) { return pick(c, "Opzioni app", "App options", "Options app", "Opciones app"); }
    public static String hintPinUnpin(Context c) {
        return pick(c, "Aggiungi / Rimuovi da Home", "Pin / Unpin Home", "Épingler / Retirer", "Fijar / Quitar de Inicio");
    }
    public static String hintSelect(Context c) { return pick(c, "Seleziona", "Select", "Sélectionner", "Seleccionar"); }
    public static String hintEdit(Context c) { return pick(c, "Modifica", "Change", "Modifier", "Cambiar"); }
    public static String openAllAppsBtn(Context c) { return pick(c, "Apri Tutte le app", "Open All Apps", "Ouvrir Toutes les apps", "Abrir Todas las apps"); }
    public static String activeCount(Context c, int n) {
        return pick(c,
                n == 1 ? "1 attiva" : n + " attive",
                n == 1 ? "1 active" : n + " active",
                n == 1 ? "1 active" : n + " actives",
                n == 1 ? "1 activa" : n + " activas");
    }
    public static String wifiOn(Context c) { return "Wi-Fi"; }
    public static String wifiOff(Context c) { return pick(c, "Offline", "Offline", "Hors ligne", "Sin conexión"); }
    public static String hintBackKey(Context c) { return pick(c, "Indietro", "Back", "Retour", "Atrás"); }
    public static String hintReturn(Context c) { return pick(c, "Torna", "Return", "Revenir", "Volver"); }
    public static String hintMove(Context c) { return pick(c, "Sposta", "Move", "Déplacer", "Mover"); }
    public static String hintSave(Context c) { return pick(c, "Salva", "Save", "Enregistrer", "Guardar"); }
    public static String hintCancel(Context c) { return pick(c, "Annulla", "Cancel", "Annuler", "Cancelar"); }
    public static String hintFavorites(Context c) { return pick(c, "Preferiti", "Favorites", "Favoris", "Favoritos"); }

    // ---- All Apps Drawer ----
    public static String drawerSubtitle(Context c, int total, int pinned) {
        return pick(c,
                total + " installate · " + pinned + " nella Home",
                total + " installed · " + pinned + " on Home",
                total + " installées · " + pinned + " sur l'accueil",
                total + " instaladas · " + pinned + " en Inicio");
    }
    public static String drawerHints(Context c) {
        return pick(c,
                "Menu  Aggiungi / Info    ·    Indietro  Chiudi",
                "Menu  Pin / Info    ·    Back  Close",
                "Menu  Épingler / Infos    ·    Retour  Fermer",
                "Menú  Fijar / Info    ·    Atrás  Cerrar");
    }
    public static String tabApps(Context c) { return pick(c, "App", "Apps", "Apps", "Apps"); }
    public static String tabHome(Context c) { return pick(c, "Su Home", "On Home", "Sur l'accueil", "En Inicio"); }
    public static String tabAll(Context c) { return pick(c, "Tutte", "All", "Toutes", "Todas"); }
    public static String tabSystem(Context c) { return pick(c, "Sistema", "System", "Système", "Sistema"); }
    public static String allAppsEmptyTitle(Context c) { return pick(c, "Nessuna app in questa sezione", "No apps in this view", "Aucune app dans cette vue", "No hay apps en esta vista"); }
    public static String allAppsEmptyDesc(Context c) { return pick(c, "Cambia filtro oppure fissa un'app sulla Home con Hold OK.", "Switch filter or pin an app to Home with Hold OK.", "Changez de filtre ou épinglez une app avec Hold OK.", "Cambia el filtro o fija una app en Inicio con Hold OK."); }
    public static String badgeHome(Context c) { return "HOME"; }
    public static String badgeApk(Context c) { return "APK"; }
    public static String inputsActiveGroup(Context c) { return pick(c, "ATTIVE", "ACTIVE", "ACTIVES", "ACTIVAS"); }
    public static String inputsIdleGroup(Context c) { return pick(c, "NESSUN SEGNALE", "NO SIGNAL", "AUCUN SIGNAL", "SIN SEÑAL"); }
    public static String settingsSub(Context c) { return pick(c, "Sistema, display e rete", "System, display and network", "Système, affichage et réseau", "Sistema, pantalla y red"); }
    public static String settingsGroupSystem(Context c) { return pick(c, "SISTEMA", "SYSTEM", "SYSTÈME", "SISTEMA"); }
    public static String settingsGroupDisplay(Context c) { return pick(c, "DISPLAY E ASPETTO", "DISPLAY & APPEARANCE", "AFFICHAGE ET APPARENCE", "PANTALLA Y APARIENCIA"); }
    public static String settingsGroupNetwork(Context c) { return pick(c, "RETE E RIPRISTINO", "NETWORK & RESTORE", "RÉSEAU ET RESTAURATION", "RED Y RESTAURACIÓN"); }
    public static String setColorfulThemeTitle(Context c) { return pick(c, "Tema colorato", "Colorful Theme", "Thème coloré", "Tema colorido"); }
    public static String setColorfulThemeDesc(Context c) {
        return pick(c,
                "Card con gradienti colorati e bagliore ambientale",
                "Colorful gradient cards with ambient glow",
                "Cartes dégradées colorées avec halo ambiant",
                "Tarjetas con degradados de color y brillo ambiental");
    }

    // ---- Common Buttons & Dialog Labels ----
    public static String btnDone(Context c) { return pick(c, "Fine", "Done", "Terminé", "Listo"); }
    public static String btnBack(Context c) { return pick(c, "Indietro", "Back", "Retour", "Atrás"); }
    public static String labelClose(Context c) { return pick(c, "Chiudi", "Close", "Fermer", "Cerrar"); }

    // ---- Context Menu & App Info ----
    public static String ctxSubtitle(Context c, String cat) {
        return pick(c, "Azioni app · " + cat, "App actions · " + cat,
                "Actions de l'app · " + cat, "Acciones de la app · " + cat);
    }
    public static String ctxMoveTitle(Context c) { return pick(c, "Sposta nella Home", "Move on Home", "Déplacer sur l'accueil", "Mover en Inicio"); }
    public static String ctxMoveDesc(Context c) { return pick(c, "Riordina nella fila principale", "Reorder on the main row", "Réorganiser sur la rangée principale", "Reordenar en la fila principal"); }
    public static String ctxRemoveTitle(Context c) { return pick(c, "Rimuovi dalla Home", "Remove from Home", "Retirer de l'accueil", "Quitar de Inicio"); }
    public static String ctxRemoveDesc(Context c) { return pick(c, "Resta disponibile in Tutte le app", "Still available in All Apps", "Reste dans Toutes les apps", "Sigue disponible en Todas las apps"); }
    public static String ctxPinTitle(Context c) { return pick(c, "Aggiungi alla Home", "Pin to Home", "Épingler à l'accueil", "Fijar en Inicio"); }
    public static String ctxPinDesc(Context c) { return pick(c, "Fissa nella fila principale", "Pin to the main row", "Épingler sur la rangée principale", "Fijar en la fila principal"); }
    public static String ctxInfoTitle(Context c) { return pick(c, "Info app & diagnostica", "App Info & diagnostics", "Infos app et diagnostic", "Info y diagnóstico"); }
    public static String ctxInfoDesc(Context c) { return pick(c, "Package, versione e impostazioni Android", "Package, version and Android settings", "Paquet, version et paramètres Android", "Paquete, versión y ajustes de Android"); }
    public static String ctxUninstallTitle(Context c) { return pick(c, "Disinstalla", "Uninstall", "Désinstaller", "Desinstalar"); }
    public static String ctxUninstallDesc(Context c) { return pick(c, "Rimuovi l'app dal dispositivo", "Remove the app from this device", "Supprimer l'app de l'appareil", "Eliminar la app del dispositivo"); }

    public static String infoLaunch(Context c, String app) { return pick(c, "Avvia " + app, "Launch " + app, "Lancer " + app, "Abrir " + app); }
    public static String infoSys(Context c) { return pick(c, "Info di sistema Android", "Android System Info", "Infos système Android", "Info del sistema Android"); }
    public static String infoSysDesc(Context c) { return pick(c, "Arresto forzato / Cache / Permessi", "Force stop / Cache / Permissions", "Forcer l'arrêt / Cache / Autorisations", "Forzar detención / Caché / Permisos"); }
    public static String infoLabelPkg(Context c) { return pick(c, "Package", "Package", "Paquet", "Paquete"); }
    public static String infoLabelType(Context c) { return pick(c, "Tipologia", "Type", "Type", "Tipo"); }
    public static String infoLabelSize(Context c) { return pick(c, "Dimensione", "Size", "Taille", "Tamaño"); }
    public static String infoLabelVersion(Context c) { return pick(c, "Versione", "Version", "Version", "Versión"); }

    // ---- Inputs Sheet ----
    public static String inputsSubtitle(Context c) { return pick(c, "Seleziona sorgente video della TV", "Select TV video source", "Sélectionnez la source vidéo TV", "Selecciona la fuente de vídeo"); }
    public static String inputActive(Context c) { return pick(c, "Attivo", "Active", "Actif", "Activo"); }
    public static String inputReady(Context c) { return pick(c, "Pronto", "Ready", "Prêt", "Listo"); }
    public static String inputIdle(Context c) { return pick(c, "Inattivo", "Idle", "Inactif", "Inactivo"); }

    // ---- Settings Modal ----
    public static String settingsTitle(Context c) { return pick(c, "Impostazioni Launcher", "Launcher Settings", "Paramètres du lanceur", "Ajustes del lanzador"); }
    public static String settingsSubtitle(Context c) {
        return pick(c,
                "Tasto Home, lingua, stanza e preferenze schermo",
                "Home button, language, room and display preferences",
                "Bouton Accueil, langue, pièce et affichage",
                "Botón Inicio, idioma, habitación y pantalla");
    }
    public static String settingsSubtitleFire(Context c) {
        return pick(c,
                "Tasto Home Fire OS, lingua, stanza e preferenze schermo",
                "Fire OS Home button, language, room and display preferences",
                "Bouton Accueil Fire OS, langue, pièce et affichage",
                "Botón Inicio Fire OS, idioma, habitación y pantalla");
    }
    public static String settingsSubtitleAtv(Context c) {
        return pick(c,
                "Home predefinita Android TV, lingua, stanza e schermo",
                "Default Android TV Home, language, room and display",
                "Accueil Android TV par défaut, langue, pièce et affichage",
                "Inicio Android TV predeterminado, idioma, habitación y pantalla");
    }
    public static String setHomeTitle(Context c) { return pick(c, "Configurazione e Tasto Home", "Setup & Home Button", "Configuration et Accueil", "Configuración e Inicio"); }
    public static String setHomeDescFire(Context c) { return pick(c, "Instant Home, accessibilità e opzioni Fire OS", "Instant Home, Accessibility & Fire OS options", "Instant Home, accessibilité et options Fire OS", "Instant Home, accesibilidad y opciones Fire OS"); }
    public static String setHomeDescAtv(Context c) { return pick(c, "Gestisci la Home predefinita Android TV", "Manage default Android TV Home", "Gérer l'accueil Android TV par défaut", "Gestionar el Inicio Android TV predeterminado"); }

    public static String badgeDefault(Context c) { return pick(c, "PREDEF.", "DEFAULT", "DÉFAUT", "PREDET."); }
    public static String badgeAccessibility(Context c) { return pick(c, "ACCESS.", "ACCESS.", "ACCESS.", "ACCES."); }
    public static String badgeRollback(Context c) { return pick(c, "RIPRISTINA", "RESTORE", "RESTAURER", "RESTAURAR"); }
    public static String badgeDrawer(Context c) { return pick(c, "Tutte", "All Apps", "Toutes", "Todas"); }

    public static String setLangTitle(Context c) { return pick(c, "Lingua", "Language", "Langue", "Idioma"); }
    public static String setLangDesc(Context c) { return pick(c, "Premi OK per cambiare (IT · EN · FR · ES)", "Press OK to switch (IT · EN · FR · ES)", "Appuyez sur OK pour changer (IT · EN · FR · ES)", "Pulsa OK para cambiar (IT · EN · FR · ES)"); }

    // ---- TV Room / Location ----
    public static final String[] ROOM_KEYS = {
            "living_room", "bedroom", "kitchen", "study",
            "cinema_room", "kids_room", "dining_room", "guest_room", "basement"
    };

    public static String roomLabel(Context c, String key) {
        if ("bedroom".equals(key)) return pick(c, "Camera da letto", "Bedroom", "Chambre", "Dormitorio");
        if ("kitchen".equals(key)) return pick(c, "Cucina", "Kitchen", "Cuisine", "Cocina");
        if ("study".equals(key)) return pick(c, "Studio", "Study", "Bureau", "Estudio");
        if ("cinema_room".equals(key)) return pick(c, "Sala Cinema", "Cinema Room", "Salle Cinéma", "Sala de Cine");
        if ("kids_room".equals(key)) return pick(c, "Cameretta", "Kids Room", "Chambre enfants", "Habitación niños");
        if ("dining_room".equals(key)) return pick(c, "Sala da pranzo", "Dining Room", "Salle à manger", "Comedor");
        if ("guest_room".equals(key)) return pick(c, "Camera ospiti", "Guest Room", "Chambre d'amis", "Cuarto de invitados");
        if ("basement".equals(key)) return pick(c, "Taverna", "Basement", "Sous-sol", "Sótano");
        if ("custom".equals(key)) {
            String custom = LauncherPrefs.getCustomRoom(c);
            if (custom != null && custom.trim().length() > 0) return custom.trim();
        }
        return pick(c, "Soggiorno", "Living Room", "Salon", "Salón");
    }

    public static String currentRoomDisplay(Context c) {
        return roomLabel(c, LauncherPrefs.getRoomKey(c));
    }

    public static String setRoomTitle(Context c) {
        return pick(c, "Posizione TV", "TV Location", "Emplacement TV", "Ubicación TV");
    }
    public static String setRoomDesc(Context c) {
        return pick(c, "Scegli la stanza mostrata in alto a destra", "Choose the room name shown in the top-right pill", "Choisissez la pièce affichée en haut à droite", "Elige la habitación que aparece arriba a la derecha");
    }
    public static String roomPickerSubtitle(Context c) {
        return pick(c, "Seleziona una stanza o inserisci un nome personalizzato", "Select a room or enter a custom name", "Sélectionnez une pièce ou saisissez un nom", "Selecciona una habitación o escribe un nombre");
    }
    public static String roomCustomOption(Context c) {
        return pick(c, "Personalizzato…", "Custom…", "Personnalisé…", "Personalizado…");
    }
    public static String roomCustomOptionDesc(Context c) {
        return pick(c, "Scrivi il nome della stanza con la tastiera", "Type a custom room name", "Saisissez un nom de pièce personnalisé", "Escribe un nombre personalizado");
    }
    public static String roomCustomDialogTitle(Context c) {
        return pick(c, "Nome stanza personalizzato", "Custom room name", "Nom de pièce personnalisé", "Nombre personalizado");
    }
    public static String roomCustomHint(Context c) {
        return pick(c, "Es. Camera, Mansarda, Studio…", "e.g. Bedroom, Attic, Loft…", "Ex. Chambre, Grenier, Bureau…", "Ej. Dormitorio, Ático, Estudio…");
    }
    public static String btnSave(Context c) { return pick(c, "Salva", "Save", "Enregistrer", "Guardar"); }
    public static String btnCancel(Context c) { return pick(c, "Annulla", "Cancel", "Annuler", "Cancelar"); }
    public static String toastRoomSaved(Context c, String room) {
        return pick(c, "Posizione: " + room, "Location: " + room, "Emplacement : " + room, "Ubicación: " + room);
    }

    public static String setOverscanTitle(Context c) { return pick(c, "Margini schermo (Overscan)", "Screen Margins (Overscan)", "Marges écran (Overscan)", "Márgenes pantalla (Overscan)"); }
    public static String setOverscanDesc(Context c) { return pick(c, "Mostra i bordi di sicurezza 5% H / 4% V", "Show 5% horizontal / 4% vertical safe edges", "Afficher les marges 5% H / 4% V", "Mostrar márgenes seguros 5% H / 4% V"); }

    public static String setApkTitle(Context c) { return pick(c, "Badge APK su app non-TV", "APK Badges on Non-TV Apps", "Badges APK sur apps non-TV", "Insignias APK en apps no-TV"); }
    public static String setApkDesc(Context c) { return pick(c, "Mostra il tag APK sulle app senza banner TV", "Show subtle APK tag on apps without a TV banner", "Afficher un badge APK sur les apps sans bannière TV", "Mostrar etiqueta APK en apps sin banner TV"); }

    public static String setDimmerTitle(Context c) { return pick(c, "Dimmer notturno", "Night Dimmer", "Gradateur nocturne", "Atenuador nocturno"); }
    public static String setDimmerDesc(Context c) { return pick(c, "Riduce la luminosità in ambienti bui", "Reduces screen brightness in dark rooms", "Réduit la luminosité dans le noir", "Reduce el brillo en habitaciones oscuras"); }

    public static String setWifiTitle(Context c) { return pick(c, "Wi-Fi / Rete", "Wi-Fi / Network", "Wi-Fi / Réseau", "Wi-Fi / Red"); }
    public static String setWifiDesc(Context c) { return pick(c, "Apri configurazione di rete della TV", "Open TV network settings", "Ouvrir les paramètres réseau TV", "Abrir ajustes de red de la TV"); }

    public static String setAmazonTitle(Context c) { return pick(c, "Apri Home Amazon", "Open Amazon Home", "Ouvrir l'accueil Amazon", "Abrir Inicio de Amazon"); }
    public static String setAmazonDesc(Context c) { return pick(c, "Visita temporanea — premi Home per tornare qui", "Temporary visit — press Home to return", "Visite temporaire — Accueil pour revenir", "Visita temporal — pulsa Inicio para volver"); }

    public static String setRestoreAtvTitle(Context c) {
        return pick(c, "Ripristina launcher originale", "Restore Original Launcher",
                "Restaurer le lanceur d'origine", "Restaurar lanzador original");
    }
    public static String setRestoreAtvDesc(Context c) {
        return pick(c, "Riabilita Google / Android TV Home al tasto Home",
                "Re-enable Google / Android TV Home for the Home button",
                "Réactiver Google / Android TV Home pour le bouton Accueil",
                "Reactivar Google / Android TV Home para el botón Inicio");
    }

    // ---- Buy Me a Coffee ----
    public static String setCoffeeTitle(Context c) { return "Buy Me a Coffee"; }
    public static String setCoffeeDesc(Context c) {
        return pick(c,
                "Supporta Onyx Launcher con un caffè",
                "Support Onyx Launcher with a coffee",
                "Soutenez Onyx Launcher avec un café",
                "Apoya a Onyx Launcher con un café");
    }
    public static String coffeeModalSubtitle(Context c) {
        return pick(c,
                "Scansiona con la fotocamera del telefono",
                "Scan with your phone camera",
                "Scannez avec l'appareil photo du téléphone",
                "Escanea con la cámara del teléfono");
    }
    public static String coffeeThanks(Context c) {
        return pick(c,
                "Grazie per supportare questo progetto gratuito e open-source",
                "Thanks for supporting this free, open-source project",
                "Merci de soutenir ce projet gratuit et open-source",
                "Gracias por apoyar este proyecto gratuito y open-source");
    }

    public static String setSysTitle(Context c) { return pick(c, "Impostazioni TV di sistema", "System TV Settings", "Paramètres système TV", "Ajustes del sistema TV"); }
    public static String setSysDesc(Context c) { return pick(c, "Schermo, audio, telecomandi e applicazioni", "Display, audio, remotes and apps", "Affichage, audio, télécommandes et apps", "Pantalla, audio, mandos y aplicaciones"); }

    // ---- Toasts ----
    public static String toastNeedTwo(Context c) { return pick(c, "Servono almeno 2 app per riordinare", "Need at least 2 apps to reorder", "Il faut au moins 2 apps pour réorganiser", "Se necesitan al menos 2 apps para reordenar"); }
    public static String toastMoveMode(Context c) { return pick(c, "Riordino: ← → e OK per salvare", "Move mode: ← → and OK to save", "Déplacer : ← → puis OK pour enregistrer", "Mover: ← → y OK para guardar"); }
    public static String toastOrderSaved(Context c) { return pick(c, "Ordine salvato", "Order saved", "Ordre enregistré", "Orden guardado"); }
    public static String toastOrderCancelled(Context c) { return pick(c, "Riordino annullato", "Reorder cancelled", "Réorganisation annulée", "Reordenación cancelada"); }
    public static String toastRemoved(Context c, String app) { return pick(c, app + " rimossa dalla Home", app + " removed from Home", app + " retirée de l'accueil", app + " quitada de Inicio"); }
    public static String toastPinned(Context c, String app) { return pick(c, app + " aggiunta alla Home", app + " pinned to Home", app + " épinglée à l'accueil", app + " fijada en Inicio"); }
    public static String toastCantOpen(Context c, String app) { return pick(c, "Impossibile aprire " + app, "Unable to open " + app, "Impossible d'ouvrir " + app, "No se pudo abrir " + app); }
    public static String toastLangChanged(Context c) {
        return pick(c, "Lingua: Italiano", "Language: English", "Langue : Français", "Idioma: Español");
    }

    // ---- App Meta Descriptions ----
    public static String metaFor(Context c, String pkg, boolean isSystem) {
        if ("com.amazon.avod".equals(pkg) || "com.amazon.amazonvideo.livingroom".equals(pkg))
            return pick(c, "Film & Serie · Amazon", "Movies & Series · Amazon", "Films & Séries · Amazon", "Películas y Series · Amazon");
        if ("com.netflix.ninja".equals(pkg))
            return pick(c, "Serie Originali & Film", "Original Series & Films", "Séries Originales & Films", "Series Originales y Películas");
        if ("com.amazon.firetv.youtube".equals(pkg) || "com.google.android.youtube.tv".equals(pkg))
            return pick(c, "Video & Canali Live · YouTube", "Videos & Live Channels · YouTube", "Vidéos & Direct · YouTube", "Vídeos y En Directo · YouTube");
        if ("com.teamsmart.videomanager.tv".equals(pkg))
            return pick(c, "SmartTube · Senza pubblicità", "SmartTube · Ad-free YouTube", "SmartTube · Sans publicité", "SmartTube · Sin anuncios");
        if ("com.disney.disneyplus".equals(pkg))
            return pick(c, "Disney, Pixar, Marvel & Star Wars", "Disney, Pixar, Marvel & Star Wars", "Disney, Pixar, Marvel & Star Wars", "Disney, Pixar, Marvel y Star Wars");
        if ("com.spotify.tv.android".equals(pkg))
            return pick(c, "Musica & Podcast per TV", "Music & Podcasts for TV", "Musique & Podcasts pour TV", "Música y Podcasts para TV");
        if ("com.stremio.one".equals(pkg))
            return pick(c, "Libreria & Add-on", "Library & Add-ons", "Bibliothèque & Add-ons", "Biblioteca y Complementos");
        if ("com.plexapp.android".equals(pkg))
            return pick(c, "Libreria Media Personale", "Personal Media Library", "Bibliothèque Média Personnelle", "Biblioteca Multimedia Personal");
        if ("org.xbmc.kodi".equals(pkg))
            return pick(c, "Home Theater Open Source", "Open Source Home Theater", "Home Cinéma Open Source", "Cine en Casa Open Source");
        if ("com.apple.atve.amazon.appletv".equals(pkg))
            return pick(c, "Apple Originals & Libreria", "Apple Originals & Library", "Apple Originals & Bibliothèque", "Apple Originals y Biblioteca");
        if ("tv.twitch.android.app".equals(pkg))
            return pick(c, "Streaming & Gaming Live", "Live Gaming & Streams", "Jeux & Streams en Direct", "Gaming y Directos");
        if ("com.xiaomi.amazon.alexa".equals(pkg) || "com.amazon.vizzini".equals(pkg) || (pkg != null && pkg.contains(".alexa")))
            return pick(c, "Assistente Vocale · Alexa", "Voice Assistant · Alexa", "Assistant Vocal · Alexa", "Asistente de Voz · Alexa");
        if ("com.google.android.youtube.tvmusic".equals(pkg))
            return pick(c, "Musica & Mix · YouTube Music", "Music & Mixes · YouTube Music", "Musique & Mix · YouTube Music", "Música y Mixes · YouTube Music");
        if ("com.wbd.stream".equals(pkg) || "com.hbo.hbonow".equals(pkg))
            return pick(c, "Serie HBO, Film & Max Originals", "HBO Series, Movies & Originals", "Séries HBO, Films & Originals", "Series HBO, Cine y Originals");
        if ("com.cbs.ott".equals(pkg) || "com.cbs.ca".equals(pkg) || "com.viacomcbs.paramountplus".equals(pkg))
            return pick(c, "Film, Serie & Showtime", "Movies, Series & Showtime", "Films, Séries & Showtime", "Películas, Series y Showtime");
        if ("com.dazn".equals(pkg))
            return pick(c, "Sport in Diretta & On Demand", "Live Sports & On Demand", "Sport en Direct & Replay", "Deportes en Directo y Bajo Demanda");
        if ("it.rainet.androidtv".equals(pkg) || "it.rainet.raiplay".equals(pkg))
            return pick(c, "Canali Live & On Demand · Rai", "Live Channels & On Demand · Rai", "Direct & Replay · Rai", "Directo y Bajo Demanda · Rai");
        if ("com.mediaset.infinitytv".equals(pkg) || "it.mediaset.infinitytv".equals(pkg))
            return pick(c, "Cinema, Serie & TV · Mediaset", "Cinema, Series & TV · Mediaset", "Cinéma, Séries & TV · Mediaset", "Cine, Series y TV · Mediaset");
        if ("it.telecomitalia.cubovision".equals(pkg))
            return pick(c, "Serie, Film & Sport · TIMVISION", "Series, Films & Sports · TIMVISION", "Séries, Films & Sport · TIMVISION", "Series, Cine y Deporte · TIMVISION");
        if ("com.crunchyroll.crunchyroid".equals(pkg))
            return pick(c, "Anime in Simulcast", "Simulcast Anime", "Anime en Simulcast", "Anime en Simulcast");
        if ("com.mubi".equals(pkg))
            return pick(c, "Cinema d'Autore Selezionato", "Curated Arthouse Cinema", "Cinéma d'Auteur Sélectionné", "Cine de Autor Seleccionado");
        if ("tv.pluto.android".equals(pkg))
            return pick(c, "Canali TV Gratuiti Live", "Free Live TV Channels", "Chaînes TV Gratuites en Direct", "Canales TV Gratis en Directo");
        if ("com.tubitv".equals(pkg))
            return pick(c, "Film & Serie Gratuiti", "Free Movies & TV", "Films & Séries Gratuits", "Películas y Series Gratis");
        if ("org.jellyfin.androidtv".equals(pkg))
            return pick(c, "Server Media Self-Hosted", "Self-Hosted Media Server", "Serveur Média Auto-hébergé", "Servidor Multimedia Propio");
        if ("org.videolan.vlc".equals(pkg))
            return pick(c, "Player Multimediale Universale", "Universal Media Player", "Lecteur Multimédia Universel", "Reproductor Multimedia Universal");
        if ("com.valvesoftware.steamlink".equals(pkg))
            return pick(c, "Giochi PC in Streaming", "PC Game Streaming", "Jeux PC en Streaming", "Juegos de PC en Streaming");
        if ("com.airconsole.androidtv".equals(pkg))
            return pick(c, "Party Games sulla TV", "TV Party Games", "Jeux de Soirée sur TV", "Juegos Party en TV");
        if ("com.amazon.bueller.music".equals(pkg))
            return pick(c, "Musica & Playlist HD", "HD Music & Playlists", "Musique & Playlists HD", "Música y Playlists HD");
        if ("com.amazon.tv.settings.v2".equals(pkg) || "com.android.tv.settings".equals(pkg))
            return pick(c, "Schermo, Rete & Audio", "Display, Network & Sound", "Affichage, Réseau & Son", "Pantalla, Red y Sonido");
        return isSystem
                ? pick(c, "Applicazione di sistema", "System application", "Application système", "Aplicación del sistema")
                : pick(c, "Applicazione installata", "Installed application", "Application installée", "Aplicación instalada");
    }

    public static String categorySystem(Context c) { return pick(c, "Sistema", "System", "Système", "Sistema"); }
    public static String categoryTvApp(Context c) { return pick(c, "App TV", "TV App", "App TV", "App TV"); }

    // ---- SetupActivity strings ----
    public static String setupPageTitle(Context c) {
        return pick(c,
                "Configura Onyx Launcher",
                "Set up Onyx Launcher",
                "Configurer Onyx Launcher",
                "Configurar Onyx Launcher");
    }
    public static String setupReadyBadge(Context c) {
        return pick(c, "Pronto", "Ready", "Prêt", "Listo");
    }
    public static String setupPendingBadge(Context c) {
        return pick(c, "Da completare", "Setup needed", "À terminer", "Por completar");
    }
    public static String setupSubtitleFire(Context c) {
        return pick(c,
                "Configura il tasto Home istantaneo senza disabilitare il launcher Amazon.",
                "Set up instant Home button redirection without disabling Amazon's launcher.",
                "Configurez le bouton Accueil instantané sans désactiver le lanceur Amazon.",
                "Configura el botón Inicio instantáneo sin deshabilitar el lanzador de Amazon.");
    }
    public static String setupSubtitleAtv(Context c) {
        return pick(c,
                "Configura Onyx Launcher come Home predefinita sulla TV (sempre reversibile).",
                "Set Onyx Launcher as the default Home app directly on your TV (always reversible).",
                "Définissez Onyx Launcher comme accueil par défaut sur la TV (toujours réversible).",
                "Configura Onyx Launcher como Inicio predeterminado en la TV (siempre reversible).");
    }
    public static String setupStatusHeading(Context c) {
        return pick(c, "Stato sistema", "System status", "État du système", "Estado del sistema");
    }
    public static String setupSectionSetup(Context c) { return pick(c, "PASSAGGI RICHIESTI", "REQUIRED STEPS", "ÉTAPES REQUISES", "PASOS REQUERIDOS"); }
    public static String setupSectionReady(Context c) { return pick(c, "PRONTO ALL'USO", "READY TO USE", "PRÊT À L'EMPLOI", "LISTO PARA USAR"); }
    public static String setupSectionBackup(Context c) { return pick(c, "ALTERNATIVE E RIPRISTINO (OPZIONALI)", "ALTERNATIVES & BACKUP (OPTIONAL)", "OPTIONS ET RESTAURATION (OPTIONNEL)", "ALTERNATIVAS Y RESPALDO (OPCIONAL)"); }
    public static String setupOpenLauncher(Context c) {
        return pick(c, "Apri Onyx Launcher", "Open Onyx Launcher", "Ouvrir Onyx Launcher", "Abrir Onyx Launcher");
    }
    public static String setupOpenLauncherDesc(Context c) {
        return pick(c,
                "Completa la configurazione e vai alla schermata principale.",
                "Finish setup and go to the main screen.",
                "Terminer la configuration et ouvrir l'accueil.",
                "Completa la configuración e ir al inicio.");
    }
    public static String setupFooterSafety(Context c) {
        return pick(c,
                "Il launcher Amazon originale resta intatto. Per tornare subito ad Amazon: tieni premuto INDIETRO per 10 secondi.",
                "Amazon's stock launcher stays intact. To return to Amazon anytime: hold BACK for 10 seconds.",
                "Le lanceur Amazon reste intact. Pour revenir à Amazon : maintenez RETOUR pendant 10 secondes.",
                "El lanzador de Amazon sigue intacto. Para volver a Amazon: mantén ATRÁS durante 10 segundos.");
    }
    public static String setupFooterSafetyAtv(Context c) {
        return pick(c,
                "Puoi ripristinare il launcher originale Android TV in qualsiasi momento dalle Impostazioni.",
                "You can restore the original Android TV launcher anytime from Settings.",
                "Vous pouvez restaurer le lanceur Android TV d'origine à tout moment depuis les Paramètres.",
                "Puedes restaurar el lanzador original de Android TV en cualquier momento desde Ajustes.");
    }
    public static String setupPcCmdLabel(Context c) {
        return pick(c, "Da PC (opzionale):", "From PC (optional):", "Depuis un PC (optionnel) :", "Desde PC (opcional):");
    }

    // ---- Setup Status Rows ----
    public static String statusAdb(Context c) { return pick(c, "Debug ADB", "ADB Debugging", "Débogage ADB", "Depuración ADB"); }
    public static String statusOn(Context c) { return pick(c, "Attivo", "On", "Actif", "Activo"); }
    public static String statusOff(Context c) { return pick(c, "Disattivato", "Off", "Désactivé", "Desactivado"); }
    public static String statusGranted(Context c) { return pick(c, "Concesso", "Granted", "Accordé", "Concedido"); }
    public static String statusMissing(Context c) { return pick(c, "Mancante", "Missing", "Manquant", "Faltante"); }
    public static String statusRunning(Context c) { return pick(c, "In esecuzione", "Running", "En cours", "En ejecución"); }
    public static String statusEnabled(Context c) { return pick(c, "Abilitato", "Enabled", "Activé", "Habilitado"); }
    public static String statusStopped(Context c) { return pick(c, "Spento", "Off", "Arrêté", "Apagado"); }
    public static String statusWriteSecure(Context c) { return pick(c, "Auto-ripristino", "Auto-repair", "Auto-réparation", "Autorreparación"); }
    public static String statusReadLogs(Context c) { return pick(c, "Rilevamento rapido", "Fast detection", "Détection rapide", "Detección rápida"); }
    public static String statusOverlay(Context c) { return pick(c, "Avvio in background", "Background launch", "Lancement arrière-plan", "Inicio en segundo plano"); }
    public static String statusAccessibility(Context c) { return pick(c, "Accessibilità (backup)", "Accessibility (backup)", "Accessibilité (secours)", "Accesibilidad (respaldo)"); }
    public static String statusInstantHome(Context c) { return pick(c, "Tasto Home istantaneo", "Instant Home button", "Accueil instantané", "Inicio instantáneo"); }
    public static String statusPlatform(Context c) { return pick(c, "Piattaforma", "Platform", "Plateforme", "Plataforma"); }
    public static String statusStockLauncher(Context c) { return pick(c, "Launcher originale", "Stock launcher", "Lanceur d'origine", "Lanzador original"); }
    public static String statusStockDisabled(Context c) { return pick(c, "Disabilitato (reversibile)", "Disabled (reversible)", "Désactivé (réversible)", "Deshabilitado (reversible)"); }
    public static String statusDefaultLauncher(Context c) { return pick(c, "Launcher predefinito", "Default launcher", "Lanceur par défaut", "Lanzador predeterminado"); }
    public static String statusOtherLauncher(Context c) { return pick(c, "Altro launcher", "Other launcher", "Autre lanceur", "Otro lanzador"); }

    // ---- Instant Home (FastHome) Status & Alerts ----
    public static String fastActive(Context c) { return pick(c, "Attivo", "Active", "Actif", "Activo"); }
    public static String fastStarting(Context c) { return pick(c, "Avvio in corso…", "Starting…", "Démarrage…", "Iniciando…"); }
    public static String fastAdbOff(Context c) { return pick(c, "Debug ADB spento", "ADB Debugging off", "Débogage ADB désactivé", "Depuración ADB apagada"); }
    public static String fastVpnBlocked(Context c) { return pick(c, "Bloccato da VPN", "Blocked by VPN", "Bloqué par VPN", "Bloqueado por VPN"); }
    public static String fastNeedsSetup(Context c) { return pick(c, "Da configurare", "Needs setup", "À configurer", "Por configurar"); }
    public static String fastInactive(Context c) { return pick(c, "Inattivo", "Inactive", "Inactif", "Inactivo"); }
    public static String fastStarted(Context c) { return pick(c, "Instant Home avviato!", "Instant Home started!", "Instant Home démarré !", "¡Instant Home iniciado!"); }
    public static String fastStartFailed(Context c, String err) { return pick(c, "Instant Home non avviato: " + err, "Instant Home could not start: " + err, "Instant Home n'a pas démarré : " + err, "Instant Home no pudo iniciarse: " + err); }
    public static String fastStartingNotif(Context c) { return pick(c, "Avvio Instant Home", "Starting Instant Home", "Démarrage Instant Home", "Iniciando Instant Home"); }
    public static String fastVpnBlockedMsg(Context c, String cmd) {
        return pick(c,
                "Una VPN sempre attiva impedisce l'avvio automatico dalla TV.\n\nPuoi avviarlo da PC con:\n" + cmd,
                "An always-on VPN blocks automatic startup on the TV.\n\nYou can start it from a PC with:\n" + cmd,
                "Un VPN permanent bloque le démarrage auto sur la TV.\n\nLancez-le depuis un PC avec :\n" + cmd,
                "Una VPN siempre activa impide el inicio automático en la TV.\n\nInícialo desde un PC con:\n" + cmd);
    }
    public static String fastAdbRequiredMsg(Context c) {
        return pick(c,
                "Per avviare Instant Home attiva il Debug ADB nelle Opzioni sviluppatore.",
                "Turn on ADB Debugging in Developer options to start Instant Home.",
                "Activez le débogage ADB dans les Options développeur pour démarrer Instant Home.",
                "Activa Depuración ADB en Opciones de desarrollador para iniciar Instant Home.");
    }
    public static String fastCantStartTitle(Context c) { return pick(c, "Impossibile avviare Instant Home", "Could not start Instant Home", "Impossible de démarrer Instant Home", "No se pudo iniciar Instant Home"); }
    public static String fastReleasedBack(Context c) {
        return pick(c,
                "Onyx Launcher: tasto Home rilasciato (Indietro tenuto 10s).",
                "Onyx Launcher: Home button released (Back held 10s).",
                "Onyx Launcher : bouton Accueil libéré (Retour maintenu 10s).",
                "Onyx Launcher: botón Inicio liberado (Atrás mantenido 10s).");
    }

    // ---- Setup Actions ----
    public static String actFireAutoRerun(Context c) { return pick(c, "Riesegui setup automatico sulla TV", "Re-run automatic setup on TV", "Relancer la config auto sur la TV", "Reejecutar config automática en TV"); }
    public static String actFireAutoStart(Context c) { return pick(c, "1. Setup automatico sulla TV (Consigliato)", "1. Automatic setup on TV (Recommended)", "1. Config auto sur la TV (Recommandé)", "1. Config automática en TV (Recomendado)"); }
    public static String actFireAutoDesc(Context c) { return pick(c, "Concede i permessi necessari e avvia Instant Home.", "Grants required permissions and starts Instant Home.", "Accorde les permissions requises et lance Instant Home.", "Concede los permisos necesarios e inicia Instant Home."); }
    public static String actInstantRestart(Context c) { return pick(c, "Instant Home attivo — Riavvia", "Instant Home active — Restart", "Instant Home actif — Redémarrer", "Instant Home activo — Reiniciar"); }
    public static String actInstantStart(Context c) { return pick(c, "2. Avvia Instant Home", "2. Start Instant Home", "2. Démarrer Instant Home", "2. Iniciar Instant Home"); }
    public static String actInstantDesc(Context c) { return pick(c, "Apre Onyx Launcher subito alla pressione di Home (tieni premuto per il menu TV).", "Opens Onyx Launcher immediately on Home press (hold Home for TV menu).", "Ouvre Onyx Launcher instantanément sur Accueil (maintenir pour le menu TV).", "Abre Onyx Launcher al instante al pulsar Inicio (mantén para menú TV)."); }
    public static String actDevOptsTitle(Context c) { return pick(c, "Opzioni sviluppatore (Debug ADB)", "Developer options (ADB Debugging)", "Options développeur (Débogage ADB)", "Opciones de desarrollador (Depuración ADB)"); }
    public static String actDevOptsDescFire(Context c) { return pick(c, "Impostazioni > La mia Fire TV > Informazioni (7 click) > Debug ADB.", "Settings > My Fire TV > About (7 clicks) > ADB Debugging.", "Paramètres > Ma Fire TV > À propos (7 clics) > Débogage ADB.", "Ajustes > Mi Fire TV > Acerca de (7 clics) > Depuración ADB."); }
    public static String actDevOptsDescAtv(Context c) { return pick(c, "Impostazioni > Informazioni > Numero build (7 click) > Debug USB.", "Settings > About > Build number (7 clicks) > USB debugging.", "Paramètres > À propos > Numéro de build (7 clics) > Débogage USB.", "Ajustes > Acerca de > Número de compilación (7 clics) > Depuración USB."); }
    public static String actPcCmdsTitle(Context c) { return pick(c, "Mostra comandi ADB da PC", "Show ADB commands for PC", "Afficher les commandes ADB sur PC", "Mostrar comandos ADB para PC"); }
    public static String actPcCmdsDesc(Context c) { return pick(c, "Alternativa se usi una VPN sempre attiva o preferisci il terminale.", "Alternative if you use an always-on VPN or prefer the terminal.", "Alternative si vous utilisez un VPN permanent ou le terminal.", "Alternativa si usas una VPN siempre activa o prefieres la terminal."); }
    public static String actUndoFireTitle(Context c) { return pick(c, "Annulla setup e ripristina Home Amazon", "Undo setup and restore Amazon Home", "Annuler la config et restaurer Amazon Home", "Deshacer config y restaurar Inicio de Amazon"); }
    public static String actUndoFireDesc(Context c) { return pick(c, "Solo backup: revoca i permessi e torna alla Home Amazon.", "Backup only: revokes permissions and returns to Amazon Home.", "Secours uniquement : révoque les permissions et revient à Amazon Home.", "Solo respaldo: revoca permisos y vuelve al Inicio de Amazon."); }
    public static String actAtvAutoRerun(Context c) { return pick(c, "Riesegui setup Home predefinita", "Re-run default Home setup", "Relancer la config Accueil par défaut", "Reejecutar config de Inicio predeterminado"); }
    public static String actAtvAutoStart(Context c) { return pick(c, "Imposta come Home predefinita", "Set as default Home", "Définir comme Accueil par défaut", "Establecer como Inicio predeterminado"); }
    public static String actAtvAutoDesc(Context c) { return pick(c, "Disabilita Google Home e imposta Onyx (reversibile).", "Disables Google Home and sets Onyx (reversible).", "Désactive Google Home et définit Onyx (réversible).", "Deshabilita Google Home y fija Onyx (reversible)."); }
    public static String actAtvRestoreTitle(Context c) { return pick(c, "Ripristina launcher originale Android TV", "Restore original Android TV launcher", "Restaurer le lanceur Android TV d'origine", "Restaurar lanzador original de Android TV"); }
    public static String actAtvRestoreDesc(Context c) { return pick(c, "Solo backup: riabilita il launcher Google e torna alla vecchia Home.", "Backup only: re-enables Google launcher and returns to the old Home.", "Secours uniquement : réactive Google launcher et revient à l'ancien accueil.", "Solo respaldo: reactiva el lanzador Google y vuelve al Inicio anterior."); }

    // ---- Shared Setup / ADB Dialog Strings ----
    public static String dlgOpenSettings(Context c) { return pick(c, "Apri Impostazioni", "Open Settings", "Ouvrir Paramètres", "Abrir Ajustes"); }
    public static String dlgPcCommands(Context c) { return pick(c, "Comandi PC", "PC commands", "Commandes PC", "Comandos PC"); }
    public static String dlgShowPcCommands(Context c) { return pick(c, "Mostra comandi PC", "Show PC commands", "Afficher commandes PC", "Mostrar comandos PC"); }
    public static String dlgUsePc(Context c) { return pick(c, "Usa PC", "Use PC", "Utiliser PC", "Usar PC"); }
    public static String dlgStartSetup(Context c) { return pick(c, "Avvia setup", "Start setup", "Lancer config", "Iniciar config"); }
    public static String dlgConfigureNow(Context c) { return pick(c, "Configura ora", "Configure now", "Configurer", "Configurar ahora"); }
    public static String dlgRestoreNow(Context c) { return pick(c, "Ripristina ora", "Restore now", "Restaurer", "Restaurar ahora"); }

    public static String dlgAdbRequiredTitle(Context c) { return pick(c, "Attiva prima il Debug ADB", "Enable ADB Debugging first", "Activez d'abord le débogage ADB", "Activa primero la depuración ADB"); }
    public static String dlgAdbRequiredFireMsg(Context c) {
        return pick(c,
                "Il setup automatico usa la modalità Debug ADB interna della TV.\n\n1. Vai in Impostazioni > La mia Fire TV > Informazioni e premi 7 volte sul nome della TV.\n2. Torna indietro in Opzioni sviluppatore e attiva Debug ADB.\n3. Torna qui e avvia di nuovo il setup.",
                "Automatic setup uses the TV's local ADB Debugging.\n\n1. Go to Settings > My Fire TV > About and press OK 7 times on your TV name.\n2. Go back to Developer options and enable ADB Debugging.\n3. Return here and start setup again.",
                "La configuration automatique utilise le débogage ADB local de la TV.\n\n1. Allez dans Paramètres > Ma Fire TV > À propos et appuyez 7 fois sur le nom de la TV.\n2. Revenez dans Options développeur et activez le débogage ADB.\n3. Revenez ici et relancez la configuration.",
                "La configuración automática usa la depuración ADB local de la TV.\n\n1. Ve a Ajustes > Mi Fire TV > Acerca de y pulsa 7 veces en el nombre de la TV.\n2. Vuelve a Opciones de desarrollador y activa Depuración ADB.\n3. Vuelve aquí e inicia la configuración de nuevo.");
    }
    public static String dlgAdbRequiredAtvMsg(Context c) {
        return pick(c,
                "Su Android TV 10+, per sostituire il launcher di Google con un clic serve il Debug ADB locale attivo.\n\n1. Vai in Impostazioni > Informazioni > Numero build (premi 7 volte).\n2. Torna in Opzioni sviluppatore e attiva Debug USB / Debug ADB.\n3. Torna qui e premi di nuovo \"Imposta come Home predefinita\".",
                "On Android TV 10+, replacing the Google launcher in one click requires local ADB Debugging.\n\n1. Go to Settings > About > Build number (press 7 times).\n2. Go back to Developer options and enable USB / ADB debugging.\n3. Return here and press \"Set as default Home\" again.",
                "Sur Android TV 10+, remplacer le lanceur Google en un clic nécessite le débogage ADB local.\n\n1. Allez dans Paramètres > À propos > Numéro de build (appuyez 7 fois).\n2. Revenez dans Options développeur et activez le débogage USB / ADB.\n3. Revenez ici et sélectionnez à nouveau « Définir comme Accueil par défaut ».",
                "En Android TV 10+, sustituir el lanzador de Google con un clic requiere la depuración ADB local.\n\n1. Ve a Ajustes > Acerca de > Número de compilación (pulsa 7 veces).\n2. Vuelve a Opciones de desarrollador y activa Depuración USB / ADB.\n3. Vuelve aquí y pulsa de nuevo «Establecer como Inicio predeterminado».");
    }
    public static String dlgAdbRequiredAtvRestoreMsg(Context c) {
        return pick(c,
                "Per riattivare automaticamente il launcher originale Android TV serve il Debug ADB attivo.",
                "Re-enabling the original Android TV launcher automatically requires ADB Debugging to be on.",
                "Réactiver automatiquement le lanceur Android TV d'origine nécessite le débogage ADB.",
                "Reactivar automáticamente el lanzador original de Android TV requiere tener activa la depuración ADB.");
    }
    public static String dlgAdbRequiredUndoFireMsg(Context c) {
        return pick(c,
                "Per annullare il setup è necessario il Debug ADB attivo.",
                "ADB Debugging must be enabled to undo setup.",
                "Le débogage ADB doit être activé pour annuler la configuration.",
                "La depuración ADB debe estar activa para deshacer la configuración.");
    }

    public static String dlgTvSetupTitle(Context c) { return pick(c, "Configura direttamente sulla TV", "Set up directly on TV", "Configurer directement sur la TV", "Configurar directamente en la TV"); }
    public static String dlgTvSetupMsg(Context c, boolean hadVpn) {
        String vpnNote = hadVpn
                ? pick(c, "\n\nLa VPN verrà sospesa per qualche secondo e poi riattivata.",
                "\n\nYour VPN will pause for a few seconds and reconnect afterward.",
                "\n\nVotre VPN sera suspendu quelques secondes puis reconnecté.",
                "\n\nTu VPN se pausará unos segundos y se reconectará después.")
                : "";
        return pick(c,
                "Ci vorranno pochi secondi. La TV mostrerà due richieste:\n\n1. Richiesta di connessione: premi Giù, poi OK. È un tunnel locale verso la TV stessa (nessun traffico internet).\n\n2. Consenti debug USB: spunta \"Consenti sempre da questo computer\", poi premi OK (non Indietro).",
                "This takes a few seconds. The TV will show two prompts:\n\n1. Connection request: press Down, then OK. This is a local tunnel to the TV itself (no internet traffic).\n\n2. Allow USB debugging: check \"Always allow from this computer\", then press OK (not Back).",
                "Cela prend quelques secondes. La TV affichera deux demandes :\n\n1. Demande de connexion : appuyez sur Bas, puis OK. C'est un tunnel local vers la TV (aucun trafic internet).\n\n2. Autoriser le débogage USB : cochez « Toujours autoriser depuis cet ordinateur », puis OK (pas Retour).",
                "Esto tardará unos segundos. La TV mostrará dos avisos:\n\n1. Solicitud de conexión: pulsa Abajo y luego OK. Es un túnel local hacia la propia TV (sin tráfico de internet).\n\n2. Permitir depuración USB: marca «Permitir siempre desde este ordenador» y pulsa OK (no Atrás).")
                + vpnNote;
    }

    public static String dlgVpnBlockedTitle(Context c) { return pick(c, "VPN sempre attiva rilevata", "Always-on VPN detected", "VPN permanent détecté", "VPN siempre activa detectada"); }
    public static String dlgVpnBlockedMsg(Context c) {
        return pick(c,
                "È attiva una VPN \"sempre attiva\". Disattivala temporaneamente oppure esegui il setup da PC con ADB.",
                "An always-on VPN is active. Turn it off temporarily or run setup from a PC with ADB.",
                "Un VPN permanent est actif. Désactivez-le temporairement ou utilisez un PC avec ADB.",
                "Hay una VPN siempre activa. Desactívala temporalmente o ejecuta la configuración desde un PC con ADB.");
    }
    public static String dlgVpnBlockedRestoreMsg(Context c) {
        return pick(c,
                "Disattiva temporaneamente la VPN sempre attiva oppure esegui il ripristino da PC con ADB.",
                "Temporarily disable your always-on VPN or restore from a PC using ADB.",
                "Désactivez temporairement votre VPN permanent ou restaurez depuis un PC avec ADB.",
                "Desactiva temporalmente la VPN siempre activa o restaura desde un PC con ADB.");
    }

    public static String dlgWorkingTitle(Context c) { return pick(c, "Configurazione in corso…", "Setting up…", "Configuration en cours…", "Configurando…"); }
    public static String dlgWorkingMsg(Context c) {
        return pick(c,
                "Se compare \"Consenti debug USB?\", spunta \"Consenti sempre\" e premi OK.\nPremi Indietro o Annulla per interrompere.",
                "If \"Allow USB debugging?\" appears, check \"Always allow\" and press OK.\nPress Back or Cancel to stop.",
                "Si « Autoriser le débogage USB ? » apparaît, cochez « Toujours autoriser » et appuyez sur OK.\nAppuyez sur Retour ou Annuler pour arrêter.",
                "Si aparece «¿Permitir depuración USB?», marca «Permitir siempre» y pulsa OK.\nPulsa Atrás o Cancelar para detener.");
    }
    public static String dlgRestoringTitle(Context c) { return pick(c, "Ripristino in corso…", "Restoring…", "Restauration en cours…", "Restaurando…"); }
    public static String dlgRestoringFireMsg(Context c) {
        return pick(c,
                "L'app verrà chiusa e riaperta automaticamente.\nPremi Indietro o Annulla per interrompere.",
                "The app will close and reopen automatically.\nPress Back or Cancel to stop.",
                "L'app se fermera et se rouvrira automatiquement.\nAppuyez sur Retour ou Annuler pour arrêter.",
                "La app se cerrará y se abrirá automáticamente.\nPulsa Atrás o Cancelar para detener.");
    }
    public static String dlgTimeoutTitle(Context c) { return pick(c, "Timeout connessione ADB", "ADB connection timed out", "Délai de connexion ADB dépassé", "Tiempo de espera ADB agotado"); }
    public static String dlgTimeoutMsg(Context c) {
        return pick(c,
                "La TV non ha risposto in tempo al debug ADB locale. Riprova oppure usa il comando da PC.",
                "The TV did not respond in time to local ADB debugging. Try again or use the PC command.",
                "La TV n'a pas répondu à temps au débogage ADB local. Réessayez ou utilisez la commande PC.",
                "La TV no respondió a tiempo a la depuración ADB local. Inténtalo de nuevo o usa el comando del PC.");
    }
    public static String dlgTimeoutRestoreMsg(Context c) {
        return pick(c,
                "Il ripristino locale non ha risposto in tempo. Puoi ripristinare il launcher originale da PC con ADB.",
                "Local restore did not respond in time. You can restore the original launcher from a PC with ADB.",
                "La restauration locale n'a pas répondu à temps. Vous pouvez restaurer depuis un PC avec ADB.",
                "La restauración local no respondió a tiempo. Puedes restaurar el lanzador original desde un PC con ADB.");
    }
    public static String dlgSetupFailedTitle(Context c) { return pick(c, "Setup automatico non riuscito", "Automatic setup failed", "Échec de la configuration auto", "Error en la configuración automática"); }
    public static String dlgRestoreFailedTitle(Context c) { return pick(c, "Ripristino non riuscito", "Restore failed", "Échec de la restauration", "Error al restaurar"); }
    public static String dlgBusyTitle(Context c) { return pick(c, "Connessione occupata", "Connection busy", "Connexion occupée", "Conexión ocupada"); }
    public static String dlgBusyMsg(Context c) { return pick(c, "Riprova tra qualche secondo.", "Please try again in a few seconds.", "Réessayez dans quelques secondes.", "Inténtalo de nuevo en unos segundos."); }
    public static String dlgNoAnswerTitle(Context c) { return pick(c, "Nessuna risposta al prompt ADB", "No response to ADB prompt", "Aucune réponse à l'invite ADB", "Sin respuesta al aviso ADB"); }
    public static String dlgNoAnswerMsg(Context c) {
        return pick(c,
                "Spegni e riaccendi Debug ADB in Opzioni sviluppatore, poi riprova e premi OK (non Indietro) sul popup.",
                "Turn ADB Debugging off and back on in Developer options, then try again and press OK (not Back) on the prompt.",
                "Désactivez puis réactivez le débogage ADB dans les Options développeur, réessayez et appuyez sur OK (pas Retour).",
                "Desactiva y vuelve a activar Depuración ADB en Opciones de desarrollador, inténtalo de nuevo y pulsa OK (no Atrás).");
    }
    public static String dlgNoAnswerShort(Context c) {
        return pick(c,
                "Popup di debug USB non accettato. Riprova e spunta \"Consenti sempre\".",
                "USB debugging prompt was not accepted. Try again and check \"Always allow\".",
                "L'invite de débogage USB n'a pas été acceptée. Réessayez et cochez « Toujours autoriser ».",
                "El aviso de depuración USB no se aceptó. Inténtalo de nuevo y marca «Permitir siempre».");
    }
    public static String dlgLocalNotAllowed(Context c) {
        return pick(c,
                "Questa TV non consente la connessione locale necessaria.",
                "This TV does not allow the required local connection.",
                "Cette TV n'autorise pas la connexion locale requise.",
                "Esta TV no permite la conexión local necesaria.");
    }
    public static String dlgConnectionRefused(Context c) {
        return pick(c,
                "La richiesta di connessione è stata rifiutata.",
                "The connection request was declined.",
                "La demande de connexion a été refusée.",
                "La solicitud de conexión fue rechazada.");
    }
    public static String dlgTryAgainFromPc(Context c, String why) {
        return why + "\n\n" + pick(c,
                "Puoi completare lo stesso setup da PC o telefono con ADB.",
                "You can complete the same setup from a PC or phone with ADB.",
                "Vous pouvez effectuer la même configuration depuis un PC ou téléphone avec ADB.",
                "Puedes completar la misma configuración desde un PC o teléfono con ADB.");
    }
    public static String dlgPcSetupFireTitle(Context c) { return pick(c, "Setup da computer (ADB)", "Setup from computer (ADB)", "Configuration depuis un PC (ADB)", "Configuración desde ordenador (ADB)"); }
    public static String dlgPcSetupFireMsg(Context c, String ip, String setupCmd, String fastCmd) {
        return pick(c,
                "1. Attiva Debug ADB in Opzioni sviluppatore sulla TV.\n\n2. Da terminale sul PC esegui:\nadb connect " + ip + ":5555\n" + setupCmd + "\n\n3. Accetta il popup \"Consenti debug USB?\" sulla TV.\n\nPer avviare Instant Home anche da PC:\n" + fastCmd,
                "1. Enable ADB Debugging in Developer options on the TV.\n\n2. From a terminal on your PC, run:\nadb connect " + ip + ":5555\n" + setupCmd + "\n\n3. Accept the \"Allow USB debugging?\" prompt on the TV.\n\nTo also start Instant Home from PC:\n" + fastCmd,
                "1. Activez le débogage ADB dans les Options développeur de la TV.\n\n2. Depuis un terminal sur PC, exécutez :\nadb connect " + ip + ":5555\n" + setupCmd + "\n\n3. Acceptez l'invite « Autoriser le débogage USB ? » sur la TV.\n\nPour démarrer aussi Instant Home depuis le PC :\n" + fastCmd,
                "1. Activa Depuración ADB en Opciones de desarrollador en la TV.\n\n2. Desde una terminal en tu PC, ejecuta:\nadb connect " + ip + ":5555\n" + setupCmd + "\n\n3. Acepta el aviso «¿Permitir depuración USB?» en la TV.\n\nPara iniciar también Instant Home desde PC:\n" + fastCmd);
    }
    public static String dlgPcUndoFireTitle(Context c) { return pick(c, "Ripristina Home Amazon da PC", "Restore Amazon Home from PC", "Restaurer Amazon Home depuis un PC", "Restaurar Inicio de Amazon desde PC"); }
    public static String dlgPcSetupAtvTitle(Context c) { return pick(c, "Imposta Home da PC (ADB)", "Set Home from PC (ADB)", "Définir Accueil depuis un PC (ADB)", "Establecer Inicio desde PC (ADB)"); }
    public static String dlgPcUndoAtvTitle(Context c) { return pick(c, "Ripristina launcher da PC (ADB)", "Restore launcher from PC (ADB)", "Restaurer le lanceur depuis un PC (ADB)", "Restaurar lanzador desde PC (ADB)"); }
    public static String dlgPcRunCmd(Context c, String ip, String cmd) {
        return pick(c,
                "Esegui da terminale:\nadb connect " + ip + ":5555\n" + cmd,
                "Run from terminal:\nadb connect " + ip + ":5555\n" + cmd,
                "Exécutez depuis le terminal :\nadb connect " + ip + ":5555\n" + cmd,
                "Ejecuta desde la terminal:\nadb connect " + ip + ":5555\n" + cmd);
    }

    public static String dlgAtvEnableTitle(Context c) { return pick(c, "Imposta come Home predefinita", "Set as default Home", "Définir comme Accueil par défaut", "Establecer como Inicio predeterminado"); }
    public static String dlgAtvEnableMsg(Context c, String targets) {
        return pick(c,
                "Onyx Launcher configurerà automaticamente il tasto Home direttamente sulla TV:\n\n• Disabilita temporaneamente: " + targets + "\n• Imposta Onyx Launcher come Home predefinita\n\nÈ 100% reversibile in qualsiasi momento dalle Impostazioni del launcher.\n\nAccetta la connessione locale VPN e spunta \"Consenti sempre\" sul popup di debug USB.",
                "Onyx Launcher will configure the Home button directly on your TV:\n\n• Temporarily disables: " + targets + "\n• Sets Onyx Launcher as default Home\n\nFully reversible anytime from Launcher Settings.\n\nAccept the local VPN connection and check \"Always allow\" on the USB debugging prompt.",
                "Onyx Launcher configurera le bouton Accueil directement sur votre TV :\n\n• Désactive temporairement : " + targets + "\n• Définit Onyx Launcher comme Accueil par défaut\n\nTotalement réversible depuis les Paramètres.\n\nAcceptez la connexion VPN locale et cochez « Toujours autoriser » sur l'invite ADB.",
                "Onyx Launcher configurará el botón Inicio directamente en tu TV:\n\n• Deshabilita temporalmente: " + targets + "\n• Establece Onyx Launcher como Inicio predeterminado\n\nTotalmente reversible desde Ajustes.\n\nAcepta la conexión VPN local y marca «Permitir siempre» en el aviso de depuración USB.");
    }
    public static String dlgAtvRestoreTitle(Context c) { return pick(c, "Ripristina launcher originale", "Restore original launcher", "Restaurer le lanceur d'origine", "Restaurar lanzador original"); }
    public static String dlgAtvRestoreMsg(Context c, String targets) {
        return pick(c,
                "Il launcher originale Android TV verrà riabilitato:\n\n• " + targets + "\n\nIl tasto Home tornerà immediatamente alla schermata originale della TV.",
                "The original Android TV launcher will be re-enabled:\n\n• " + targets + "\n\nThe Home button will return immediately to the original TV screen.",
                "Le lanceur Android TV d'origine sera réactivé :\n\n• " + targets + "\n\nLe bouton Accueil reviendra immédiatement à l'écran d'origine.",
                "El lanzador original de Android TV se reactivará:\n\n• " + targets + "\n\nEl botón Inicio volverá de inmediato a la pantalla original.");
    }
    public static String dlgUndoFireTitle(Context c) { return pick(c, "Ripristina Home Amazon", "Restore Amazon Home", "Restaurer Amazon Home", "Restaurar Inicio de Amazon"); }
    public static String dlgUndoFireMsg(Context c) {
        return pick(c,
                "Il tasto Home tornerà al launcher originale Amazon. Tutti i permessi speciali verranno revocati e Instant Home rimosso.\n\nIl launcher Amazon non è mai stato disabilitato o rimosso.",
                "The Home button will return to Amazon's original launcher. All special permissions will be revoked and Instant Home removed.\n\nAmazon's launcher was never disabled or removed.",
                "Le bouton Accueil reviendra au lanceur Amazon d'origine. Toutes les permissions spéciales seront révoquées et Instant Home retiré.\n\nLe lanceur Amazon n'a jamais été désactivé ni supprimé.",
                "El botón Inicio volverá al lanzador original de Amazon. Se revocarán los permisos especiales y se eliminará Instant Home.\n\nEl lanzador de Amazon nunca fue deshabilitado ni eliminado.");
    }
    public static String dlgUndoInterruptedTitle(Context c) { return pick(c, "Ripristino interrotto", "Restore interrupted", "Restauration interrompue", "Restauración interrumpida"); }
    public static String dlgUndoInterruptedMsg(Context c) { return pick(c, "Prova dal PC.", "Try from a PC.", "Essayez depuis un PC.", "Inténtalo desde un PC."); }

    // ---- Setup / ADB Toasts ----
    public static String toastSetupCancelled(Context c) { return pick(c, "Configurazione annullata.", "Setup cancelled.", "Configuration annulée.", "Configuración cancelada."); }
    public static String toastRestoreCancelled(Context c) { return pick(c, "Ripristino annullato.", "Restore cancelled.", "Restauration annulée.", "Restauración cancelada."); }
    public static String toastConnCancelled(Context c) { return pick(c, "Connessione locale annullata.", "Local connection cancelled.", "Connexion locale annulée.", "Conexión local cancelada."); }
    public static String toastSetupDone(Context c, boolean someFailed) {
        return someFailed
                ? pick(c, "Setup completato (alcuni permessi saltati). Riavvio…", "Setup complete (some permissions skipped). Restarting…", "Config terminée (permissions ignorées). Redémarrage…", "Configuración completada (algunos permisos omitidos). Reiniciando…")
                : pick(c, "Setup completato! Riavvio per attivare i permessi…", "Setup complete! Restarting to apply permissions…", "Config terminée ! Redémarrage pour appliquer…", "¡Configuración completada! Reiniciando para aplicar…");
    }
    public static String toastAtvSetDone(Context c) { return pick(c, "Onyx Launcher impostato come Home predefinita!", "Onyx Launcher set as default Home!", "Onyx Launcher défini comme Accueil par défaut !", "¡Onyx Launcher establecido como Inicio predeterminado!"); }
    public static String toastAtvRestoreDone(Context c) { return pick(c, "Launcher originale Android TV ripristinato!", "Original Android TV launcher restored!", "Lanceur Android TV d'origine restauré !", "¡Lanzador original de Android TV restaurado!"); }
    public static String toastRetryAllow(Context c) { return pick(c, "Riprovo: spunta Consenti sempre e premi OK", "Retrying: check Always allow and press OK", "Nouvel essai : cochez Toujours autoriser et OK", "Reintentando: marca Permitir siempre y pulsa OK"); }
    public static String toastReconnectVpn(Context c) { return pick(c, "Riconnetti la tua VPN", "Reconnect your VPN", "Reconnectez votre VPN", "Reconecta tu VPN"); }
    public static String toastNotComplete(Context c, String err) { return pick(c, "Configurazione non completata (" + err + ").", "Setup not completed (" + err + ").", "Configuration incomplète (" + err + ").", "Configuración no completada (" + err + ")."); }
    public static String toastRestoreNotComplete(Context c, String err) { return pick(c, "Ripristino non completato (" + err + ").", "Restore not completed (" + err + ").", "Restauration incomplète (" + err + ").", "Restauración no completada (" + err + ")."); }
}
