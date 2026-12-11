package com.github.kusl.wifiweakspot.core.i18n.es

import com.github.kusl.wifiweakspot.core.i18n.SettingsStrings

object EsSettingsStrings : SettingsStrings {
    override val networkPreview = "Vista previa de la red"
    override val sectionBackup = "Copia de seguridad"
    override val backupScope = "Guarda mapas, imágenes de planos y mediciones de habitaciones en un archivo que elijas. No incluye ajustes ni historial de diagnósticos."
    override val exportBackup = "Guardar copia"
    override val restoreBackup = "Restaurar copia"
    override val restoreBackupExplanation = "Elige una copia de WiFi Weakspot. Los mapas se añaden como copias y se conservan las mediciones existentes. No se reemplazará tu trabajo actual."
    override val backupSaved = "Copia guardada."
    override val backupRestored = "Copia restaurada."
    override val backupAlreadyRestored = "Esta copia ya se restauró."
    override val backupExportFailed = "No se pudo guardar la copia. Comprueba el espacio libre e inténtalo de nuevo."
    override val backupRestoreFailed = "No se pudo completar la restauración. Comprueba el archivo y el espacio libre y vuelve a intentarlo con el mismo archivo."

    override val sectionScanning = "Exploración"
    override val fasterScansThrottled = "Android permite 4 escaneos cada 2 minutos"
    override val sectionAppearance = "Apariencia"
    override val themeAuto = "Auto"
    override val themeLight = "Claro"
    override val themeDark = "Oscuro"
    override val colorStyle = "Estilo de color"
    override val styleExpressive = "Expresivo"
    override val styleVibrant = "Vibrante"
    override val styleTonal = "Tonal"
    override val styleCmf = "Suave"
    override val showSignalAs = "Mostrar señal como"
    override val sectionComfort = "Comodidad"
    override val reduceMotionTitle = "Reducir animaciones"

    override val hapticsSubtitle = "Vibrar al tocar y al mostrar resultados"



    override val sectionAbout = "Acerca de"
    override fun aboutApp(appName: String) = "Acerca de ${appName}"
    override fun version(version: String) = "Versión ${version}"
    override val replayIntroTitle = "Mostrar la introducción nuevamente."
    override val wallpaperColors = "Colores del papel tapiz"
    override val colorIndigo = "Índigo"
    override val colorOrange = "Naranja"
    override val colorAmber = "Ámbar"
    override val colorGreen = "Verde"
    override val colorTeal = "verde azulado"
    override val colorCyan = "cian"
    override val colorBlue = "Azul"
    override val colorPurple = "Púrpura"
    override val colorPink = "Rosa"

    override val tagline = "Encuentra los puntos débiles de tu Wi-Fi"
    override val openSourceLicense = "Código abierto · Apache 2.0"
    override val feedbackTitle = "Comentario"
    override val feedbackBody = "Ideas e informes de errores."

    override val privacySummary = "Tus resultados se quedan en tu dispositivo, salvo que los compartas."
    override val privacyPolicy = "Política de privacidad"

    override val notNow = "Ahora no"
    override val getStarted = "empezar"
    override val welcomeHeadline = "Encuentra dónde\nfalla tu Wi-Fi"

    override val welcomeBody = "Descubre dónde falla y cómo mejorarlo."
    override val featureRoomsTitle = "Revisa cada habitación"
    override val featureRoomsBody = "Encuentra las habitaciones donde la señal es débil."

    override val featureRouterTitle = "Comprueba tu enrutador"
    override val featureRouterBody = "Mira lo rápido que responde."
    override val featureNearbyTitle = "Ver redes cercanas"
    override val featureNearbyBody = "Encuentra un canal con menos interferencias."

    override val logTitle = "Registro"
    override val logSubtitle = "Lo que hizo la app, para informar de errores"
    override val logExplanation = "WiFi Weakspot guarda un registro de lo que hace en este teléfono. No se envía nada a ningún sitio salvo que lo copies o lo compartas. El registro puede incluir nombres de redes y direcciones de dispositivos, así que revísalo antes de compartirlo."
    override val logCopy = "Copiar"
    override val logShare = "Compartir archivo"
    override val logClear = "Borrar"
    override val logCopied = "Registro copiado"
    override val logShareFailed = "No se pudo compartir el registro"
    override val logEmpty = "Todavía no hay nada registrado"
    override val logFilterAll = "Todo"
    override val logFilterInfo = "Info"
    override val logFilterWarnings = "Avisos"
    override val logFilterErrors = "Errores"
    override val reportProblem = "Informar de un problema"
    override fun logCount(shown: Int, total: Int) = "Mostrando $shown de $total líneas"
    override fun basedOn(author: String) = "Basada en WiFi Weakspot de $author"
}
