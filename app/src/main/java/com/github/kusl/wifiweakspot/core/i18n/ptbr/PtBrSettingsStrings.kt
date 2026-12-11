package com.github.kusl.wifiweakspot.core.i18n.ptbr

import com.github.kusl.wifiweakspot.core.i18n.SettingsStrings

object PtBrSettingsStrings : SettingsStrings {
    override val networkPreview = "Prévia da rede"
    override val sectionBackup = "Backup"
    override val backupScope = "Salve mapas, imagens de plantas e medições dos cômodos em um arquivo à sua escolha. Configurações e histórico de diagnósticos não estão incluídos."
    override val exportBackup = "Salvar backup"
    override val restoreBackup = "Restaurar backup"
    override val restoreBackupExplanation = "Escolha um backup do WiFi Weakspot. Os mapas serão adicionados como cópias e as medições existentes serão mantidas. Seu trabalho atual não será substituído."
    override val backupSaved = "Backup salvo."
    override val backupRestored = "Backup restaurado."
    override val backupAlreadyRestored = "Este backup já foi restaurado."
    override val backupExportFailed = "Não foi possível salvar o backup. Confira o espaço livre e tente novamente."
    override val backupRestoreFailed = "Não foi possível concluir a restauração. Confira o arquivo e o espaço livre e tente novamente com o mesmo arquivo."

    override val sectionScanning = "Buscando"
    override val fasterScansThrottled = "Android permite 4 varreduras a cada 2 minutos"
    override val sectionAppearance = "Aparência"
    override val themeAuto = "Automático"
    override val themeLight = "Claro"
    override val themeDark = "Escuro"
    override val colorStyle = "Estilo de cor"
    override val styleExpressive = "Expressivo"
    override val styleVibrant = "Vibrante"
    override val styleTonal = "Tonal"
    override val styleCmf = "Suave"
    override val showSignalAs = "Mostrar sinal como"
    override val sectionComfort = "Conforto"
    override val reduceMotionTitle = "Reduzir animações"

    override val hapticsSubtitle = "Vibrar ao tocar e ao mostrar resultados"



    override val sectionAbout = "Sobre"
    override fun aboutApp(appName: String) = "Sobre ${appName}"
    override fun version(version: String) = "Versão ${version}"
    override val replayIntroTitle = "Mostrar a introdução novamente"
    override val wallpaperColors = "Cores do papel de parede"
    override val colorIndigo = "Índigo"
    override val colorOrange = "Laranja"
    override val colorAmber = "Âmbar"
    override val colorGreen = "Verde"
    override val colorTeal = "Azul-petróleo"

    override val colorCyan = "Ciano"
    override val colorBlue = "Azul"
    override val colorPurple = "Roxo"
    override val colorPink = "Rosa"

    override val tagline = "Encontre os pontos fracos do Wi-Fi"
    override val openSourceLicense = "Código aberto · Apache 2.0"
    override val feedbackTitle = "Opinião"
    override val feedbackBody = "Ideias e relatórios de bugs"

    override val privacySummary = "Seus resultados ficam no seu dispositivo, a menos que você os compartilhe."
    override val privacyPolicy = "Política de Privacidade"

    override val notNow = "Agora não"
    override val getStarted = "Comece"
    override val welcomeHeadline = "Encontre onde\no Wi-Fi fica fraco"

    override val welcomeBody = "Veja onde o sinal cai e como melhorar."
    override val featureRoomsTitle = "Verifique todos os cômodos"
    override val featureRoomsBody = "Encontre os cômodos onde o sinal fica fraco."

    override val featureRouterTitle = "Verifique seu roteador"
    override val featureRouterBody = "Veja com que rapidez ele responde."
    override val featureNearbyTitle = "Ver redes próximas"
    override val featureNearbyBody = "Encontre um canal com menos sobreposição."

    override val logTitle = "Registro"
    override val logSubtitle = "O que o app fez, para relatar erros"
    override val logExplanation = "O WiFi Weakspot mantém um registro do que faz neste celular. Nada é enviado a lugar nenhum, a menos que você copie ou compartilhe. O registro pode incluir nomes de redes e endereços de dispositivos, então confira antes de compartilhar."
    override val logCopy = "Copiar"
    override val logShare = "Compartilhar arquivo"
    override val logClear = "Limpar"
    override val logCopied = "Registro copiado"
    override val logShareFailed = "Não foi possível compartilhar o registro"
    override val logEmpty = "Nada registrado ainda"
    override val logFilterAll = "Tudo"
    override val logFilterInfo = "Info"
    override val logFilterWarnings = "Avisos"
    override val logFilterErrors = "Erros"
    override val reportProblem = "Relatar um problema"
    override fun logCount(shown: Int, total: Int) = "Mostrando $shown de $total linhas"
    override fun basedOn(author: String) = "Baseado no WiFi Weakspot de $author"
}
